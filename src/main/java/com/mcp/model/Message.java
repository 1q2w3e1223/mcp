package com.mcp.model;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * LLM对话消息模型
 */
@Data
@Accessors(chain = true)
public class Message {
    /**
     * 消息角色：user, system, assistant
     */
    private String role;
    
    /**
     * 消息内容
     */
    private String content;
    
    /**
     * 创建用户消息
     */
    public static Message userMessage(String content) {
        return new Message().setRole("user").setContent(content);
    }
    
    /**
     * 创建系统消息
     */
    public static Message systemMessage(String content) {
        return new Message().setRole("system").setContent(content);
    }
    
    /**
     * 创建助手消息
     */
    public static Message assistantMessage(String content) {
        return new Message().setRole("assistant").setContent(content);
    }
}
