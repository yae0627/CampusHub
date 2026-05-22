package com.campushub.campusbackend.exception;

import lombok.Getter;

/**
 * CampusHub 统一业务异常（用于处理可预见的业务逻辑拦截）
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code; // 专属于该业务错误的精细化状态码

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        super(message);
        this.code = 400; // 默认业务错误码设为 400
    }
}