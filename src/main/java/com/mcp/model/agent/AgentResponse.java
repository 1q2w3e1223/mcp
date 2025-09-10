package com.mcp.model.agent;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Map;

/**
 * Agent响应模型
 */
@Data
@Accessors(chain = true)
public class AgentResponse {
    /**
     * 会话ID
     */
    private String sessionId;
    
    /**
     * 响应内容
     */
    private String content;
    
    /**
     * 是否完成
     */
    private Boolean done;
    
    /**
     * 工具调用结果
     */
    private Map<String, Object> toolResults;
}
