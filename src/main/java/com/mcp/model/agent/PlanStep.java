package com.mcp.model.agent;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Map;

/**
 * 计划步骤模型
 */
@Data
@Accessors(chain = true)
public class PlanStep {
    /**
     * 步骤ID
     */
    private Integer stepId;
    
    /**
     * 步骤描述
     */
    private String description;
    
    /**
     * 工具名称（如果需要调用工具）
     */
    private String toolName;
    
    /**
     * 工具参数（如果需要调用工具）
     */
    private Map<String, Object> toolParameters;
    
    /**
     * 步骤状态：pending, in_progress, completed, failed
     */
    private String status = "pending";
    
    /**
     * 步骤结果
     */
    private Object result;
    
    /**
     * 是否是思考步骤（不需要工具调用）
     */
    public boolean isThinkingStep() {
        return toolName == null || toolName.isEmpty();
    }
}

