package com.mcp.service.impl;

import com.alibaba.fastjson.JSON;
import com.mcp.common.ServiceException;
import com.mcp.config.LlmConfig;
import com.mcp.model.agent.AgentResponse;
import com.mcp.model.llm.LlmRequest;
import com.mcp.model.llm.LlmResponse;
import com.mcp.model.llm.LlmStreamResponse;
import com.mcp.service.LlmService;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * LLM服务实现类
 */
@Slf4j
@Service
public class LlmServiceImpl implements LlmService {

    @Autowired
    private LlmConfig llmConfig;
    
    @Autowired
    private CloseableHttpClient httpClient;
    
    /**
     * 数据块前缀
     */
    private static final String DATA_PREFIX = "data: ";
    
    /**
     * 数据结束标记
     */
    private static final String DATA_DONE = "data: [DONE]";

    @Override
    public LlmResponse callLlm(LlmRequest request) {
        if (request.getStream() != null && request.getStream()) {
            throw new ServiceException("同步调用方法不支持流式输出，请使用streamCallLlm方法");
        }
        
        try {
            HttpPost httpPost = createHttpPost(request);
            
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                if (response.getStatusLine().getStatusCode() != 200) {
                    throw new ServiceException("调用LLM API失败，状态码：" + response.getStatusLine().getStatusCode());
                }
                
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.getEntity().getContent(), StandardCharsets.UTF_8))) {
                    StringBuilder result = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                    
                    return JSON.parseObject(result.toString(), LlmResponse.class);
                }
            }
        } catch (IOException e) {
            log.error("调用LLM API出错", e);
            throw new ServiceException("调用LLM API出错: " + e.getMessage());
        }
    }

    @Override
    public String streamCallLlm(LlmRequest request, SseEmitter emitter) {
        request.setStream(true);
        StringBuilder contentBuilder = new StringBuilder();
        
        try {
            HttpPost httpPost = createHttpPost(request);
            
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                if (response.getStatusLine().getStatusCode() != 200) {
                    throw new ServiceException("调用LLM API失败，状态码：" + response.getStatusLine().getStatusCode());
                }
                
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.getEntity().getContent(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.isEmpty()) {
                            continue;
                        }
                        
                        if (DATA_DONE.equals(line)) {
                            // 发送完成事件
                            sendStreamResponse(emitter, contentBuilder.toString(), true);
                            break;
                        } else if (line.startsWith(DATA_PREFIX)) {
                            String data = line.substring(DATA_PREFIX.length());
                            try {
                                LlmStreamResponse streamResponse = JSON.parseObject(data, LlmStreamResponse.class);
                                String content = streamResponse.getFirstChoiceDelta();
                                if (content != null && !content.isEmpty()) {
                                    contentBuilder.append(content);
                                    sendStreamResponse(emitter, content, false);
                                }
                            } catch (Exception e) {
                                log.warn("解析流式响应出错: {}", data, e);
                            }
                        }
                    }
                }
            }
            
            return contentBuilder.toString();
        } catch (IOException e) {
            log.error("流式调用LLM API出错", e);
            try {
                AgentResponse errorResponse = new AgentResponse()
                        .setContent("调用LLM API出错: " + e.getMessage())
                        .setDone(true);
                emitter.send(SseEmitter.event().data(JSON.toJSONString(errorResponse)));
                emitter.complete();
            } catch (Exception ex) {
                log.error("发送错误消息失败", ex);
            }
            throw new ServiceException("流式调用LLM API出错: " + e.getMessage());
        }
    }

    @Override
    public String getDefaultSystemPrompt() {
        return "你是一个智能AI助手，可以帮助用户解决各种问题。请尽可能地提供专业、准确、有帮助的回答。";
    }
    
    /**
     * 发送流式响应
     */
    private void sendStreamResponse(SseEmitter emitter, String content, boolean done) {
        try {
            AgentResponse response = new AgentResponse()
                    .setContent(content)
                    .setDone(done);
            emitter.send(SseEmitter.event().data(JSON.toJSONString(response)));
            
            if (done) {
                emitter.complete();
            }
        } catch (IOException e) {
            log.error("发送流式响应失败", e);
        }
    }
    
    /**
     * 创建HTTP POST请求
     */
    private HttpPost createHttpPost(LlmRequest request) throws IOException {
        HttpPost httpPost = new HttpPost(llmConfig.getUrl());
        httpPost.setHeader("Content-Type", "application/json");
        httpPost.setHeader("Accept", "application/json");
        httpPost.setHeader("Connection", "keep-alive");
        httpPost.setHeader("X-OA", llmConfig.getOa());
        httpPost.setHeader("X-Token", llmConfig.getToken());
        
        String jsonRequest = JSON.toJSONString(request);
        log.debug("LLM API 请求参数: {}", jsonRequest);
        
        httpPost.setEntity(new StringEntity(jsonRequest, StandardCharsets.UTF_8));
        return httpPost;
    }
}
