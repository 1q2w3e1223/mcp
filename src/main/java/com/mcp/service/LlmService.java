package com.mcp.service;

import com.mcp.model.llm.LlmRequest;
import com.mcp.model.llm.LlmResponse;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * LLM服务接口
 */
public interface LlmService {
    
    /**
     * 同步调用LLM API
     *
     * @param request LLM请求
     * @return LLM响应
     */
    LlmResponse callLlm(LlmRequest request);
    
    /**
     * 流式调用LLM API
     *
     * @param request LLM请求
     * @param emitter 服务器发送事件发射器
     * @return 响应内容累计
     */
    String streamCallLlm(LlmRequest request, SseEmitter emitter);
    
    /**
     * 获取默认系统提示词
     *
     * @return 系统提示词
     */
    String getDefaultSystemPrompt();
}
