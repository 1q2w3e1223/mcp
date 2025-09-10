package com.mcp.agent.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.mcp.agent.registry.ToolRegistry;
import com.mcp.agent.tool.AgentTool;
import com.mcp.common.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

/**
 * Agent服务类
 */
@Slf4j
@Service
public class AgentService {
    
    @Autowired
    private ToolRegistry toolRegistry;
    
    /**
     * 执行工具
     *
     * @param toolName 工具名称
     * @param parameters 执行参数
     * @return 执行结果
     */
    public Object executeTool(String toolName, Map<String, Object> parameters) {
        log.info("执行工具: {}, 参数: {}", toolName, JSON.toJSONString(parameters));
        
        Optional<AgentTool> toolOpt = toolRegistry.getTool(toolName);
        if (!toolOpt.isPresent()) {
            throw new ServiceException(String.format("工具 '%s' 不存在", toolName));
        }
        
        AgentTool tool = toolOpt.get();
        Object result = tool.execute(parameters);
        
        log.info("工具 {} 执行结果: {}", toolName, JSON.toJSONString(result));
        return result;
    }
    
    /**
     * 获取工具描述（用于构建系统提示词）
     *
     * @return 工具描述JSON字符串
     */
    public String getToolsDescription() {
        JSONObject result = new JSONObject();
        result.put("version", "1.0");
        result.put("tools", toolRegistry.getAllTools().stream().map(tool -> {
            JSONObject toolObj = new JSONObject();
            toolObj.put("name", tool.getName());
            toolObj.put("description", tool.getDescription());
            toolObj.put("parameters", JSON.parse(tool.getParameterSchema()));
            return toolObj;
        }).toArray());
        
        return result.toJSONString();
    }
}

