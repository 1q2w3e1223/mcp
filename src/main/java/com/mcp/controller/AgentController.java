package com.mcp.controller;

import com.alibaba.fastjson.JSON;
import com.mcp.agent.service.AgentService;
import com.mcp.agent.service.PlanExecutionService;
import com.mcp.common.ApiResponse;
import com.mcp.model.agent.AgentRequest;
import com.mcp.model.agent.AgentResponse;
import com.mcp.model.agent.ExecutionPlan;
import com.mcp.model.agent.PlanStep;
import com.mcp.model.llm.LlmRequest;
import com.mcp.service.LlmService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.validation.Valid;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Agent控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    @Autowired
    private LlmService llmService;
    
    @Autowired
    private AgentService agentService;
    
    @Autowired
    private PlanExecutionService planExecutionService;

    /**
     * 发送消息给Agent，同步响应（使用plan-and-execute模式）
     */
    @PostMapping("/send")
    public ApiResponse<AgentResponse> send(@Valid @RequestBody AgentRequest request) {
        log.info("收到Agent请求: {}", request);

        String conversationId = request.getConversationId();
        
        // 创建执行计划
        ExecutionPlan plan = planExecutionService.createPlan(conversationId, request.getUserMessage());
        log.info("为会话 {} 创建了执行计划，共 {} 步", conversationId, plan.getSteps().size());
        
        // 执行所有步骤
        plan = planExecutionService.executeAllSteps(conversationId);
        
        // 生成最终响应
        String finalResponse = planExecutionService.generateFinalResponse(conversationId, request.getUserMessage());
        
        // 构建并返回响应
        AgentResponse response = new AgentResponse()
                .setSessionId(conversationId)
                .setContent(finalResponse)
                .setDone(true);
        
        // 添加执行计划到响应中
        Map<String, Object> toolResults = new HashMap<>();
        toolResults.put("plan", plan);
        response.setToolResults(toolResults);
        
        return ApiResponse.success(response);
    }
    
    /**
     * 发送消息给Agent，流式响应（使用plan-and-execute模式）
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamSend(@Valid @RequestBody AgentRequest request) {
        log.info("收到流式Agent请求: {}", request);
        
        // 如果会话ID为空，生成新的会话ID
        if (request.getConversationId() == null || request.getConversationId().isEmpty()) {
            request.setConversationId(UUID.randomUUID().toString());
        }
        String conversationId = request.getConversationId();
        
        // 创建SSE发射器，设置超时时间为两分钟
        SseEmitter emitter = new SseEmitter(180000L);
        
        // 设置超时和完成处理器
        emitter.onTimeout(() -> {
            log.info("流式响应超时，会话ID: {}", conversationId);
            try {
                sendStreamResponse(emitter, "处理超时，请重试", true);
            } catch (IOException e) {
                log.error("发送超时消息失败", e);
            } finally {
                emitter.complete();
            }
        });
        
        emitter.onCompletion(() -> {
            log.info("流式响应完成，会话ID: {}", conversationId);
            planExecutionService.clearPlan(conversationId); // 清除执行计划缓存
        });
        
        // 在另一个线程中处理请求
        Thread thread = new Thread(() -> {
            try {
                // 发送规划中的消息
                sendStreamResponse(emitter, "正在规划如何回答您的问题...", false);
                
                // 创建执行计划
                ExecutionPlan plan = planExecutionService.createPlan(conversationId, request.getUserMessage());
                sendStreamResponse(emitter, "已创建执行计划，开始执行...\n\n计划概要：" + plan.getSummary(), false);
                
                // 逐步执行
                for (PlanStep step : plan.getSteps()) {
                    // 发送正在执行的步骤信息
                    sendStreamResponse(emitter, "执行步骤 " + step.getStepId() + ": " + step.getDescription(), false);
                    
                    // 执行步骤
                    PlanStep executedStep = planExecutionService.executeNextStep(conversationId);
                    
                    // 根据执行结果发送消息
                    if ("completed".equals(executedStep.getStatus())) {
                        sendStreamResponse(emitter, "步骤 " + executedStep.getStepId() + " 执行成功", false);
                    } else if ("failed".equals(executedStep.getStatus())) {
                        sendStreamResponse(emitter, "步骤 " + executedStep.getStepId() + " 执行失败: " + executedStep.getResult(), false);
                        
                        // 尝试重新规划
                        sendStreamResponse(emitter, "正在重新规划...", false);
                        plan = planExecutionService.replan(conversationId);
                        sendStreamResponse(emitter, "已重新规划，继续执行...", false);
                    }
                }
                
                // 生成最终响应
                String finalResponse = planExecutionService.generateFinalResponse(conversationId, request.getUserMessage());
                sendStreamResponse(emitter, "\n\n最终回答：\n" + finalResponse, true);
                
            } catch (Exception e) {
                log.error("流式处理出错", e);
                try {
                    sendStreamResponse(emitter, "处理过程中出错: " + e.getMessage(), true);
                } catch (IOException ex) {
                    log.error("发送错误消息失败", ex);
                }
            }
        });
        thread.setDaemon(true);
        thread.start();
        
        return emitter;
    }
    
    /**
     * 获取执行计划
     */
    @GetMapping("/plan/{sessionId}")
    public ApiResponse<ExecutionPlan> getPlan(@PathVariable String sessionId) {
        ExecutionPlan plan = planExecutionService.getPlan(sessionId);
        if (plan == null) {
            return ApiResponse.error(404, "找不到会话 " + sessionId + " 的执行计划");
        }
        return ApiResponse.success(plan);
    }
    
    /**
     * 发送流式响应
     */
    private void sendStreamResponse(SseEmitter emitter, String content, boolean done) throws IOException {
        AgentResponse response = new AgentResponse()
                .setContent(content)
                .setDone(done);
                
        emitter.send(SseEmitter.event().data(JSON.toJSONString(response)));
        
        if (done) {
            emitter.complete();
        }
    }
}