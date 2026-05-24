package com.campushub.campusbackend.interfaces.common;

/**
 * 统一接口响应体。
 *
 * @param <T> 响应数据类型
 */
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;

    /**
     * 无参构造器。
     */
    public ApiResponse() {
    }

    /**
     * 创建响应体。
     *
     * @param code 状态码
     * @param message 提示消息
     * @param data 响应数据
     */
    public ApiResponse(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 返回成功响应。
     *
     * @param message 成功消息
     * @param data 响应数据
     * @param <T> 数据类型
     * @return 携带数据的成功响应
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(2000, message, data);
    }

    /**
     * 返回失败响应。
     *
     * @param code 错误码
     * @param message 错误消息
     * @param <T> 数据类型
     * @return 失败响应，data 为 null
     */
    public static <T> ApiResponse<T> fail(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
