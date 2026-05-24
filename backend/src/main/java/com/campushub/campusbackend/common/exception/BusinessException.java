package com.campushub.campusbackend.common.exception;

/**
 * 业务异常，携带错误码和业务描述信息。
 */
public class BusinessException extends RuntimeException {
    private final int code;

    /**
     * 使用错误码创建业务异常，消息取自错误码默认描述。
     *
     * @param errorCode 错误码
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * 使用错误码和自定义消息创建业务异常。
     *
     * @param errorCode 错误码
     * @param message 自定义描述
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public int getCode() {
        return code;
    }
}
