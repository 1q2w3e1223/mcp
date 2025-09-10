package com.mcp.agent.registry;

import com.mcp.agent.tool.AgentTool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 工具注册表
 */
@Component
public class ToolRegistry {
    
    @Autowired
    private ApplicationContext applicationContext;
    
    /**
     * 工具注册表，key为工具名称，value为工具实例
     */
    private final Map<String, AgentTool> tools = new HashMap<>();
    
    /**
     * 初始化注册表，自动注册所有实现了AgentTool接口的Spring Bean
     */
    @PostConstruct
    public void init() {
        Map<String, AgentTool> toolBeans = applicationContext.getBeansOfType(AgentTool.class);
        toolBeans.values().forEach(this::register);
    }
    
    /**
     * 注册工具
     *
     * @param tool 工具实例
     */
    public void register(AgentTool tool) {
        tools.put(tool.getName(), tool);
    }
    
    /**
     * 获取工具
     *
     * @param name 工具名称
     * @return 工具实例
     */
    public Optional<AgentTool> getTool(String name) {
        return Optional.ofNullable(tools.get(name));
    }
    
    /**
     * 获取所有注册的工具
     *
     * @return 工具集合
     */
    public Collection<AgentTool> getAllTools() {
        return tools.values();
    }
    
    /**
     * 获取所有工具的描述
     *
     * @return 工具名称到描述的映射
     */
    public Map<String, String> getAllToolsDescription() {
        Map<String, String> descriptions = new HashMap<>();
        tools.forEach((name, tool) -> descriptions.put(name, tool.getDescription()));
        return descriptions;
    }
    
    /**
     * 获取所有工具的参数schema
     *
     * @return 工具名称到参数schema的映射
     */
    public Map<String, String> getAllToolsParameterSchema() {
        Map<String, String> schemas = new HashMap<>();
        tools.forEach((name, tool) -> schemas.put(name, tool.getParameterSchema()));
        return schemas;
    }
}

