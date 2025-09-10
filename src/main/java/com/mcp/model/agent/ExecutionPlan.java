package com.mcp.model.agent;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 执行计划模型
 */
@Data
@Accessors(chain = true)
public class ExecutionPlan {
    /**
     * 计划ID
     */
    private String planId;
    
    /**
     * 计划概要
     */
    private String summary;
    
    /**
     * 计划步骤列表
     */
    private List<PlanStep> steps = new ArrayList<>();
    
    /**
     * 添加步骤
     */
    public ExecutionPlan addStep(PlanStep step) {
        this.steps.add(step);
        return this;
    }
    
    /**
     * 添加步骤
     */
    public ExecutionPlan addStep(String description, String toolName, Map<String, Object> toolParameters) {
        PlanStep step = new PlanStep()
                .setStepId(this.steps.size() + 1)
                .setDescription(description)
                .setToolName(toolName)
                .setToolParameters(toolParameters)
                .setStatus("pending");
        this.steps.add(step);
        return this;
    }
    
    /**
     * 添加思考步骤
     */
    public ExecutionPlan addThinkingStep(String description) {
        PlanStep step = new PlanStep()
                .setStepId(this.steps.size() + 1)
                .setDescription(description)
                .setStatus("pending");
        this.steps.add(step);
        return this;
    }
    
    /**
     * 获取下一个待执行步骤
     */
    public PlanStep getNextPendingStep() {
        return this.steps.stream()
                .filter(step -> "pending".equals(step.getStatus()))
                .findFirst()
                .orElse(null);
    }
    
    /**
     * 更新步骤状态
     */
    public ExecutionPlan updateStepStatus(Integer stepId, String status, Object result) {
        this.steps.stream()
                .filter(step -> step.getStepId().equals(stepId))
                .findFirst()
                .ifPresent(step -> {
                    step.setStatus(status);
                    step.setResult(result);
                });
        return this;
    }
    
    /**
     * 是否所有步骤都已完成
     */
    public boolean isCompleted() {
        return this.steps.stream()
                .allMatch(step -> "completed".equals(step.getStatus()) || "failed".equals(step.getStatus()));
    }
}