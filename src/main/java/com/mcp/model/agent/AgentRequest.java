package com.mcp.model.agent;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import java.util.Map;

/**
 * Agent请求模型
 */
@Data
@Accessors(chain = true)
public class AgentRequest {
    /**
     * 用户消息
     */
    @NotBlank(message = "用户消息不能为空")
    private String userMessage;
    
    /**
     * 会话ID
     */
    private String conversationId;
    
    /**
     * 是否流式输出
     */
    private Boolean stream = false;
    
    /**
     * 用户信息
     */
    private Map<String, Object> userInfo;
}
