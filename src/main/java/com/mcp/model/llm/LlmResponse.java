package com.mcp.model.llm;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * LLM API响应模型
 */
@Data
@Accessors(chain = true)
public class LlmResponse {
    /**
     * 响应ID
     */
    private String id;
    
    /**
     * 响应对象类型
     */
    private String object;
    
    /**
     * 创建时间戳
     */
    private Long created;
    
    /**
     * 使用的模型
     */
    private String model;
    
    /**
     * 选择结果
     */
    private List<Choice> choices;
    
    /**
     * 使用的tokens信息
     */
    private Usage usage;
    
    /**
     * 获取第一个选择的内容
     */
    public String getFirstChoiceContent() {
        if (choices != null && !choices.isEmpty()) {
            Choice choice = choices.get(0);
            if (choice != null && choice.getMessage() != null) {
                return choice.getMessage().getContent();
            }
        }
        return null;
    }
    
    /**
     * 选择结果内部类
     */
    @Data
    public static class Choice {
        private Integer index;
        private Message message;
        private String finishReason;
    }
    
    /**
     * 消息内部类
     */
    @Data
    public static class Message {
        private String role;
        private String content;
    }
    
    /**
     * 使用情况内部类
     */
    @Data
    public static class Usage {
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer totalTokens;
    }
}
