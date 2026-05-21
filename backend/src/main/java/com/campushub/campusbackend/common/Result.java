package com.campushub.campusbackend.common;

import lombok.Data;

/**
 * 全端统一响应大包装
 */
@Data
public class Result<T> {
    private Integer code;    // 状态码
    private String message;  // 提示信息
    private T data;          // 承载的数据

    // 成功静态
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("success");
        result.setData(data);
        return result;
    }

    // 失败静态
    public static <T> Result<T> error(Integer code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(null);
        return result;
    }
}