package com.mcp.model.llm;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * LLM API流式响应模型
 */
@Data
@Accessors(chain = true)
public class LlmStreamResponse {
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
     * 获取第一个选择的内容
     */
    public String getFirstChoiceDelta() {
        if (choices != null && !choices.isEmpty() && choices.get(0) != null && 
            choices.get(0).getDelta() != null && choices.get(0).getDelta().getContent() != null) {
            return choices.get(0).getDelta().getContent();
        }
        return "";
    }
    
    /**
     * 选择结果内部类
     */
    @Data
    public static class Choice {
        private Integer index;
        private Delta delta;
        private String finishReason;
    }
    
    /**
     * Delta内部类（流式输出的增量信息）
     */
    @Data
    public static class Delta {
        private String role;
        private String content;
    }
}
