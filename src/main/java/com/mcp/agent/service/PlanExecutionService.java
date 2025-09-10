package com.mcp.agent.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.mcp.agent.registry.ToolRegistry;
import com.mcp.agent.tool.AgentTool;
import com.mcp.common.ServiceException;
import com.mcp.model.Message;
import com.mcp.model.agent.ExecutionPlan;
import com.mcp.model.agent.PlanStep;
import com.mcp.model.llm.LlmRequest;
import com.mcp.model.llm.LlmResponse;
import com.mcp.service.LlmService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 计划执行服务
 */
@Slf4j
@Service
public class PlanExecutionService {
    
    @Autowired
    private LlmService llmService;
    
    @Autowired
    private AgentService agentService;
    
    @Autowired
    private ToolRegistry toolRegistry;
    
    /**
     * 执行计划缓存，key为会话ID
     */
    private final Map<String, ExecutionPlan> planCache = new ConcurrentHashMap<>();
    
    /**
     * 为用户查询生成执行计划
     */
    public ExecutionPlan createPlan(String sessionId, String userQuery) {
        log.info("为会话 {} 创建执行计划，查询：{}", sessionId, userQuery);
        
        // 构建系统提示词，包括工具描述和计划格式要求
        String systemPrompt = "你是一个能够规划和执行任务的AI助手。用户会提供一个查询，你需要规划如何解决这个问题。\n\n";
        systemPrompt += "可用工具：\n" + agentService.getToolsDescription() + "\n\n";
        systemPrompt += "请生成一个执行计划，包括以下内容：\n";
        systemPrompt += "1. 总体概述：简要描述解决用户问题的方法\n";
        systemPrompt += "2. 步骤列表：每个步骤包括描述、是否需要工具调用，如果需要则指定工具名称和参数\n";
        systemPrompt += "将计划以JSON格式返回，格式如下：\n";
        systemPrompt += "{\n";
        systemPrompt += "  \"summary\": \"总体概述\",\n";
        systemPrompt += "  \"steps\": [\n";
        systemPrompt += "    {\n";
        systemPrompt += "      \"description\": \"步骤描述\",\n";
        systemPrompt += "      \"toolName\": \"工具名称，如不需要调用工具则为null\",\n";
        systemPrompt += "      \"toolParameters\": {\"参数名\": \"参数值\"}\n";
        systemPrompt += "    }\n";
        systemPrompt += "  ]\n";
        systemPrompt += "}\n";
        systemPrompt += "\n只返回JSON格式的计划，不要有其他内容。";

        // 构建LLM请求
        LlmRequest llmRequest = new LlmRequest()
                .setModel("gpt-3.5-turbo") // 使用当前模型
                .addSystemMessage(systemPrompt)
                .addUserMessage("请根据我的问题制定执行计划：" + userQuery);

        // 调用LLM服务
        LlmResponse llmResponse = llmService.callLlm(llmRequest);
        String content = llmResponse.getFirstChoiceContent();
        log.info("收到计划响应：{}", content);

        // 解析计划
        try {
            JSONObject planJson = JSON.parseObject(content);
            ExecutionPlan plan = new ExecutionPlan()
                    .setPlanId(UUID.randomUUID().toString())
                    .setSummary(planJson.getString("summary"));

            List<JSONObject> stepsJson = planJson.getJSONArray("steps").toJavaList(JSONObject.class);
            for (int i = 0; i < stepsJson.size(); i++) {
                JSONObject stepJson = stepsJson.get(i);
                PlanStep step = new PlanStep()
                        .setStepId(i + 1)
                        .setDescription(stepJson.getString("description"))
                        .setToolName(stepJson.getString("toolName"))
                        .setToolParameters(stepJson.getObject("toolParameters", Map.class))
                        .setStatus("pending");
                plan.getSteps().add(step);
            }

            // 缓存计划
            planCache.put(sessionId, plan);
            return plan;
        } catch (Exception e) {
            log.error("解析执行计划出错", e);
            throw new ServiceException("解析执行计划出错：" + e.getMessage());
        }
    }

    /**
     * 执行下一个步骤
     */
    public PlanStep executeNextStep(String sessionId) {
        ExecutionPlan plan = planCache.get(sessionId);
        if (plan == null) {
            throw new ServiceException("找不到会话 " + sessionId + " 的执行计划");
        }

        PlanStep nextStep = plan.getNextPendingStep();
        if (nextStep == null) {
            // 所有步骤都已执行完毕
            return null;
        }

        // 更新步骤状态为执行中
        nextStep.setStatus("in_progress");

        try {
            if (nextStep.isThinkingStep()) {
                // 思考步骤，直接标记为完成
                nextStep.setStatus("completed");
                nextStep.setResult("思考完成");
            } else {
                // 工具调用步骤
                String toolName = nextStep.getToolName();
                Map<String, Object> parameters = nextStep.getToolParameters();

                // 验证工具是否存在
                Optional<AgentTool> toolOpt = toolRegistry.getTool(toolName);
                if (!toolOpt.isPresent()) {
                    nextStep.setStatus("failed");
                    nextStep.setResult("找不到工具：" + toolName);
                    return nextStep;
                }

                // 执行工具
                Object result = agentService.executeTool(toolName, parameters);
                nextStep.setStatus("completed");
                nextStep.setResult(result);
            }
        } catch (Exception e) {
            log.error("执行步骤出错", e);
            nextStep.setStatus("failed");
            nextStep.setResult("执行出错：" + e.getMessage());
        }

        return nextStep;
    }

    /**
     * 执行所有步骤
     */
    public ExecutionPlan executeAllSteps(String sessionId) {
        while (true) {
            PlanStep step = executeNextStep(sessionId);
            if (step == null) {
                break;
            }
            
            // 如果步骤执行失败，尝试重新规划
            if ("failed".equals(step.getStatus())) {
                replan(sessionId);
            }
        }
        
        return planCache.get(sessionId);
    }

    /**
     * 重新规划
     */
    public ExecutionPlan replan(String sessionId) {
        ExecutionPlan currentPlan = planCache.get(sessionId);
        if (currentPlan == null) {
            throw new ServiceException("找不到会话 " + sessionId + " 的执行计划");
        }

        // 构建系统提示词
        String systemPrompt = "你是一个能够规划和执行任务的AI助手。之前的执行计划中有一些步骤失败了，请重新规划剩余的步骤。\n\n";
        systemPrompt += "可用工具：\n" + agentService.getToolsDescription() + "\n\n";
        systemPrompt += "请生成一个新的执行计划，包括以下内容：\n";
        systemPrompt += "1. 总体概述：简要描述解决用户问题的方法\n";
        systemPrompt += "2. 步骤列表：每个步骤包括描述、是否需要工具调用，如果需要则指定工具名称和参数\n";
        systemPrompt += "将计划以JSON格式返回，格式如下：\n";
        systemPrompt += "{\n";
        systemPrompt += "  \"summary\": \"总体概述\",\n";
        systemPrompt += "  \"steps\": [\n";
        systemPrompt += "    {\n";
        systemPrompt += "      \"description\": \"步骤描述\",\n";
        systemPrompt += "      \"toolName\": \"工具名称，如不需要调用工具则为null\",\n";
        systemPrompt += "      \"toolParameters\": {\"参数名\": \"参数值\"}\n";
        systemPrompt += "    }\n";
        systemPrompt += "  ]\n";
        systemPrompt += "}\n";
        systemPrompt += "\n只返回JSON格式的计划，不要有其他内容。";

        // 构建当前执行状态信息
        StringBuilder statusInfo = new StringBuilder();
        statusInfo.append("当前执行计划：").append(currentPlan.getSummary()).append("\n\n");
        statusInfo.append("步骤执行状态：\n");
        
        for (PlanStep step : currentPlan.getSteps()) {
            statusInfo.append("步骤 ").append(step.getStepId()).append(": ")
                    .append(step.getDescription()).append("\n");
            statusInfo.append("状态: ").append(step.getStatus()).append("\n");
            
            if (step.getResult() != null) {
                statusInfo.append("结果: ").append(JSON.toJSONString(step.getResult())).append("\n");
            }
            statusInfo.append("\n");
        }

        // 构建LLM请求
        LlmRequest llmRequest = new LlmRequest()
                .setModel("gpt-3.5-turbo") // 使用当前模型
                .addSystemMessage(systemPrompt)
                .addUserMessage("以下是当前执行状态，请重新规划后续步骤：\n" + statusInfo);

        // 调用LLM服务
        LlmResponse llmResponse = llmService.callLlm(llmRequest);
        String content = llmResponse.getFirstChoiceContent();
        log.info("收到重新规划响应：{}", content);

        // 解析新计划
        try {
            JSONObject planJson = JSON.parseObject(content);
            
            // 保留原计划ID和已成功执行的步骤
            ExecutionPlan newPlan = new ExecutionPlan()
                    .setPlanId(currentPlan.getPlanId())
                    .setSummary(planJson.getString("summary"));

            // 添加已执行的步骤
            for (PlanStep oldStep : currentPlan.getSteps()) {
                if ("completed".equals(oldStep.getStatus())) {
                    newPlan.getSteps().add(oldStep);
                }
            }

            // 添加新的步骤
            List<JSONObject> stepsJson = planJson.getJSONArray("steps").toJavaList(JSONObject.class);
            int nextStepId = newPlan.getSteps().size() + 1;
            
            for (JSONObject stepJson : stepsJson) {
                PlanStep step = new PlanStep()
                        .setStepId(nextStepId++)
                        .setDescription(stepJson.getString("description"))
                        .setToolName(stepJson.getString("toolName"))
                        .setToolParameters(stepJson.getObject("toolParameters", Map.class))
                        .setStatus("pending");
                newPlan.getSteps().add(step);
            }

            // 更新缓存
            planCache.put(sessionId, newPlan);
            return newPlan;
        } catch (Exception e) {
            log.error("解析重新规划出错", e);
            throw new ServiceException("解析重新规划出错：" + e.getMessage());
        }
    }

    /**
     * 生成最终响应
     */
    public String generateFinalResponse(String sessionId, String userQuery) {
        ExecutionPlan plan = planCache.get(sessionId);
        if (plan == null) {
            throw new ServiceException("找不到会话 " + sessionId + " 的执行计划");
        }

        // 构建系统提示词
        String systemPrompt = "你是一个专业的AI助手，现在你需要根据执行计划的结果，生成一个完整、准确、有用的回答给用户。\n";
        systemPrompt += "请使用执行计划中每个步骤的结果，组织一个连贯的回答。确保你的回答：\n";
        systemPrompt += "1. 直接回答用户的问题\n";
        systemPrompt += "2. 包含所有相关的信息\n";
        systemPrompt += "3. 简洁明了，避免不必要的解释\n";
        systemPrompt += "4. 使用适当的格式使信息易于理解\n";
        systemPrompt += "不要提及你执行的步骤和计划，直接给出最终答案即可。";

        // 构建执行结果信息
        StringBuilder resultInfo = new StringBuilder();
        resultInfo.append("用户查询: ").append(userQuery).append("\n\n");
        resultInfo.append("执行计划: ").append(plan.getSummary()).append("\n\n");
        resultInfo.append("步骤执行结果:\n");
        
        for (PlanStep step : plan.getSteps()) {
            resultInfo.append("步骤 ").append(step.getStepId()).append(": ")
                    .append(step.getDescription()).append("\n");
            resultInfo.append("状态: ").append(step.getStatus()).append("\n");
            
            if (step.getResult() != null) {
                resultInfo.append("结果: ").append(JSON.toJSONString(step.getResult())).append("\n");
            }
            resultInfo.append("\n");
        }

        // 构建LLM请求
        LlmRequest llmRequest = new LlmRequest()
                .setModel("gpt-3.5-turbo") // 使用当前模型
                .addSystemMessage(systemPrompt)
                .addUserMessage("请根据以下执行结果，生成对用户问题的最终回答：\n" + resultInfo);

        // 调用LLM服务
        LlmResponse llmResponse = llmService.callLlm(llmRequest);
        return llmResponse.getFirstChoiceContent();
    }

    /**
     * 获取执行计划
     */
    public ExecutionPlan getPlan(String sessionId) {
        return planCache.get(sessionId);
    }

    /**
     * 清除执行计划
     */
    public void clearPlan(String sessionId) {
        planCache.remove(sessionId);
    }
}

