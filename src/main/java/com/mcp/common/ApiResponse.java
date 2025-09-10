package com.mcp.common;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 通用API响应结构
 */
@Data
@Accessors(chain = true)
public class ApiResponse<T> {
    /**
     * 状态码
     */
    private Integer code;
    
    /**
     * 状态信息
     */
    private String message;
    
    /**
     * 响应数据
     */
    private T data;
    
    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 静态成功响应方法
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<T>()
                .setCode(200)
                .setMessage("操作成功")
                .setData(data)
                .setSuccess(true);
    }

    /**
     * 静态失败响应方法
     */
    public static <T> ApiResponse<T> error(Integer code, String message) {
        return new ApiResponse<T>()
                .setCode(code)
                .setMessage(message)
                .setData(null)
                .setSuccess(false);
    }
}
