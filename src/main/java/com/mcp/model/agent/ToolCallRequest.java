package com.mcp.model.agent;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 工具调用请求模型
 */
@Data
@Accessors(chain = true)
public class ToolCallRequest {
    /**
     * 工具名称
     */
    @NotBlank(message = "工具名称不能为空")
    private String toolName;
    
    /**
     * 工具参数
     */
    @NotNull(message = "工具参数不能为空")
    private Map<String, Object> parameters;
    
    /**
     * 会话ID
     */
    private String sessionId;
}

