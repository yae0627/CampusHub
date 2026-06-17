package com.campushub.campusbackend.application.user.service;

import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;

/**
 * 认证应用服务接口。
 */
public interface AuthApplicationService {

    /**
     * 用户注册。
     *
     * @param request 注册请求
     * @return 注册结果
     */
    RegisterResponse register(RegisterRequest request);

    /**
     * 用户登录。
     *
     * @param request 登录请求
     * @return 登录结果
     */
    LoginResponse login(LoginRequest request);

    /**
     * 用户退出登录。
     *
     * @param token 当前认证令牌
     */
    void logout(String token);
}
