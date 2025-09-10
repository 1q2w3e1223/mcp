package com.mcp.agent.tool;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * Agent工具抽象基类
 */
@Slf4j
public abstract class AbstractAgentTool implements AgentTool {
    
    /**
     * 验证参数是否符合Schema定义
     *
     * @param parameters 参数
     * @return 是否有效
     */
    protected boolean validateParameters(Map<String, Object> parameters) {
        // 简单的参数检查，实际项目中可以使用JSON Schema验证
        if (parameters == null) {
            return false;
        }
        
        // 在子类中实现具体的验证逻辑
        return true;
    }
    
    /**
     * 构建错误响应
     * 
     * @param message 错误信息
     * @return 错误响应
     */
    protected Map<String, Object> buildErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", message);
        return response;
    }
    
    /**
     * 构建成功响应
     * 
     * @param data 响应数据
     * @return 成功响应
     */
    protected Map<String, Object> buildSuccessResponse(Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", data);
        return response;
    }
    
    /**
     * 执行工具的包装方法，添加日志和异常处理
     *
     * @param parameters 执行参数
     * @return 执行结果
     */
    @Override
    public final Object execute(Map<String, Object> parameters) {
        log.info("执行工具: {}, 参数: {}", getName(), JSON.toJSONString(parameters));
        try {
            // 参数验证
            if (!validateParameters(parameters)) {
                String errorMsg = "参数验证失败";
                log.error("工具 {} 执行失败: {}, 参数: {}", getName(), errorMsg, JSON.toJSONString(parameters));
                return buildErrorResponse(errorMsg);
            }
            
            // 执行实际的工具逻辑
            Object result = doExecute(parameters);
            log.info("工具 {} 执行成功, 结果: {}", getName(), JSON.toJSONString(result));
            return result;
        } catch (Exception e) {
            String errorMsg = "执行出错: " + e.getMessage();
            log.error("工具 {} 执行异常: {}", getName(), errorMsg, e);
            return buildErrorResponse(errorMsg);
        }
    }
    
    /**
     * 实际执行工具的方法，子类需要实现
     *
     * @param parameters 执行参数
     * @return 执行结果
     * @throws Exception 执行异常
     */
    protected abstract Object doExecute(Map<String, Object> parameters) throws Exception;
}
