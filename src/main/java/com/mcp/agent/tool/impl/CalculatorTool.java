package com.mcp.agent.tool.impl;

import com.mcp.agent.tool.AbstractAgentTool;
import org.springframework.stereotype.Component;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.util.Map;

/**
 * 计算器工具
 */
@Component
public class CalculatorTool extends AbstractAgentTool {

    @Override
    public String getName() {
        return "calculator";
    }

    @Override
    public String getDescription() {
        return "执行数学计算，支持基本的数学运算如加减乘除、幂运算等";
    }

    @Override
    public String getParameterSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"expression\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"数学表达式，如'2 + 2'、'(3 * 4) / 2'等\"\n" +
               "    }\n" +
               "  },\n" +
               "  \"required\": [\"expression\"]\n" +
               "}";
    }

    @Override
    protected boolean validateParameters(Map<String, Object> parameters) {
        if (!super.validateParameters(parameters)) {
            return false;
        }
        
        // 检查必须参数
        return parameters.containsKey("expression");
    }

    @Override
    protected Object doExecute(Map<String, Object> parameters) throws Exception {
        String expression = (String) parameters.get("expression");
        
        // 使用JavaScript引擎执行数学表达式
        ScriptEngineManager manager = new ScriptEngineManager();
        ScriptEngine engine = manager.getEngineByName("JavaScript");
        
        // 对表达式进行安全检查，只允许包含数字、运算符和括号
        if (!isExpressionSafe(expression)) {
            return buildErrorResponse("表达式包含不安全的字符，只允许数字、运算符和括号");
        }
        
        try {
            Object result = engine.eval(expression);
            return buildSuccessResponse(result);
        } catch (Exception e) {
            return buildErrorResponse("计算错误：" + e.getMessage());
        }
    }
    
    /**
     * 检查表达式是否安全（只包含数字、运算符和括号）
     */
    private boolean isExpressionSafe(String expression) {
        // 允许的字符：数字、基本运算符、括号、点、空格
        return expression.matches("^[\\d\\s+\\-*/.()%^]+$");
    }
}

