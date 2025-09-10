package com.mcp.model.llm;

import com.mcp.model.Message;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * LLM API请求模型
 */
@Data
@Accessors(chain = true)
public class LlmRequest {
    /**
     * 请求模型名称
     */
    private String model;
    
    /**
     * 消息列表
     */
    private List<Message> messages = new ArrayList<>();
    
    /**
     * 是否流式输出
     */
    private Boolean stream = false;
    
    /**
     * 温度参数：0-1之间，越高创造性越强
     */
    private Float temperature = 0.7f;
    
    /**
     * 最大生成的tokens
     */
    private Integer maxTokens = 4000;
    
    /**
     * 附加参数
     */
    private Map<String, Object> extraParams;
    
    /**
     * 添加用户消息
     */
    public LlmRequest addUserMessage(String content) {
        this.messages.add(Message.userMessage(content));
        return this;
    }
    
    /**
     * 添加系统消息
     */
    public LlmRequest addSystemMessage(String content) {
        this.messages.add(Message.systemMessage(content));
        return this;
    }
    
    /**
     * 添加助手消息
     */
    public LlmRequest addAssistantMessage(String content) {
        this.messages.add(Message.assistantMessage(content));
        return this;
    }
}
