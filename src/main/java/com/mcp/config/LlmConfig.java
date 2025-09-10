package com.mcp.config;

import lombok.Data;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LLM配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "llm.api")
public class LlmConfig {
    /**
     * API URL
     */
    private String url;
    
    /**
     * 超时时间（毫秒）
     */
    private int timeout = 60000;
    
    /**
     * OA账号
     */
    private String oa;
    
    /**
     * 访问令牌
     */
    private String token;
    
    /**
     * HTTP客户端Bean
     */
    @Bean
    public CloseableHttpClient httpClient() {
        RequestConfig requestConfig = RequestConfig.custom()
                .setSocketTimeout(timeout)
                .setConnectTimeout(30000)
                .setConnectionRequestTimeout(30000)
                .build();
                
        return HttpClients.custom()
                .setDefaultRequestConfig(requestConfig)
                .build();
    }
}
