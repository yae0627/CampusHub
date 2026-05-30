package com.campushub.campusbackend.interfaces.common.exception;

import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器，统一返回 ApiResponse 格式。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
        HttpStatus status = isTokenError(ex.getCode())
            ? HttpStatus.UNAUTHORIZED
            : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status)
            .body(ApiResponse.fail(ex.getCode(), ex.getMessage()));
    }

    /**
     * 判断错误码是否属于令牌类错误。
     *
     * @param code 错误码
     * @return true 表示令牌非法、缺失、过期或已登出
     */
    private boolean isTokenError(int code) {
        return code >= 40100 && code <= 40103;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ApiResponse.fail(ErrorCode.VALIDATION_ERROR.getCode(), ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.fail(ErrorCode.INTERNAL_ERROR.getCode(), ErrorCode.INTERNAL_ERROR.getMessage()));
    }

    /**
     * 处理乐观锁异常（版本号冲突）。
     * 当并发更新导致版本号不匹配时抛出此异常。
     */
    @ExceptionHandler(org.springframework.orm.ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLockException(
            org.springframework.orm.ObjectOptimisticLockingFailureException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiResponse.fail(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), 
                ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getMessage()));
    }
}
