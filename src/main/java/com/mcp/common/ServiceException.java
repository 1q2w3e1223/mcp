package com.mcp.common;

import lombok.Getter;

/**
 * 业务服务异常类
 */
@Getter
public class ServiceException extends RuntimeException {
    /**
     * 错误码
     */
    private final Integer code;

    /**
     * 构造函数
     * @param message 异常消息
     */
    public ServiceException(String message) {
        super(message);
        this.code = 500;
    }

    /**
     * 构造函数
     * @param code 错误码
     * @param message 异常消息
     */
    public ServiceException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
