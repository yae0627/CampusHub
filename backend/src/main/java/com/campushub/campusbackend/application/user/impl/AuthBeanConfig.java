package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.domain.user.service.AuthService;
import com.campushub.campusbackend.domain.user.service.PasswordService;
import com.campushub.campusbackend.domain.user.service.TokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 认证相关 Bean 配置。
 */
@Configuration
public class AuthBeanConfig {

    /**
     * 创建认证领域服务 Bean。
     *
     * @param userRepository 用户仓储
     * @param passwordService 密码服务
     * @param tokenService 令牌服务
     * @return 认证领域服务实例
     */
    @Bean
    public AuthService authService(
        UserRepository userRepository,
        PasswordService passwordService,
        TokenService tokenService
    ) {
        return new AuthService(userRepository, passwordService, tokenService);
    }
}
