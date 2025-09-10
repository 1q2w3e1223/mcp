package com.mcp.agent.tool;

import java.util.Map;

/**
 * Agent工具接口
 */
public interface AgentTool {
    
    /**
     * 获取工具名称
     * 
     * @return 工具名称
     */
    String getName();
    
    /**
     * 获取工具描述
     * 
     * @return 工具描述
     */
    String getDescription();
    
    /**
     * 获取工具参数Schema
     * 
     * @return 参数Schema定义 (JSON格式)
     */
    String getParameterSchema();
    
    /**
     * 执行工具
     * 
     * @param parameters 执行参数
     * @return 执行结果
     */
    Object execute(Map<String, Object> parameters);
}
