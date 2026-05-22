package com.campushub.campusbackend.exception;

import com.campushub.campusbackend.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 升级版全局异常拦截器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 级别一：精准拦截可预见的业务自定义异常
     * 无论是权限不足（403）、资源不存在（404）还是状态错误（400），都能完美透传给前端
     */
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.warn("【业务逻辑拦截】状态码: {}, 原因: {}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 级别二：拦截未知的系统崩溃（如空指针、数据库断开、数组越界）
     * 统一返回 500，保护底层堆栈隐私，防止泄露给前端
     */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("【核心崩溃拦截】系统遭遇未知未知致命打击: ", e);
        return Result.error(500, "服务器开小差了，请联系平台管理员处理！");
    }
}