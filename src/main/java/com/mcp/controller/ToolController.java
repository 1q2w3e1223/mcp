package com.mcp.controller;

import com.mcp.agent.registry.ToolRegistry;
import com.mcp.agent.service.AgentService;
import com.mcp.common.ApiResponse;
import com.mcp.model.agent.ToolCallRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

/**
 * 工具控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/tools")
public class ToolController {

    @Autowired
    private AgentService agentService;
    
    @Autowired
    private ToolRegistry toolRegistry;
    
    /**
     * 获取所有可用工具
     */
    @GetMapping
    public ApiResponse<Map<String, String>> getAllTools() {
        return ApiResponse.success(toolRegistry.getAllToolsDescription());
    }
    
    /**
     * 获取工具参数Schema
     */
    @GetMapping("/schema/{toolName}")
    public ApiResponse<String> getToolSchema(@PathVariable String toolName) {
        return toolRegistry.getTool(toolName)
                .map(tool -> ApiResponse.success(tool.getParameterSchema()))
                .orElseGet(() -> ApiResponse.error(404, "工具不存在"));
    }
    
    /**
     * 执行工具
     */
    @PostMapping("/execute")
    public ApiResponse<Object> executeTool(@Valid @RequestBody ToolCallRequest request) {
        log.info("收到工具调用请求: {}", request);
        Object result = agentService.executeTool(request.getToolName(), request.getParameters());
        return ApiResponse.success(result);
    }
    
    /**
     * 获取工具描述（用于构建系统提示词）
     */
    @GetMapping("/description")
    public ApiResponse<String> getToolsDescription() {
        return ApiResponse.success(agentService.getToolsDescription());
    }
}

