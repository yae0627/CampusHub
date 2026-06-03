package com.campushub.campusbackend.application.common;

import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.domain.user.service.TokenService;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * 认证上下文解析服务。
 */
@Service
public class AuthContextService {
    private final TokenService tokenService;
    private final UserRepository userRepository;

    /**
     * 创建认证上下文解析服务。
     *
     * @param tokenService 令牌服务
     * @param userRepository 用户仓储
     */
    public AuthContextService(TokenService tokenService, UserRepository userRepository) {
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
    }

    /**
     * 从请求头解析认证上下文。
     *
     * @param authorizationHeader Authorization 请求头
     * @return 认证上下文
     */
    public AuthContext resolve(String authorizationHeader) {
        String token = extractToken(authorizationHeader);
        if (!tokenService.validateToken(token)) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
        Long userId = tokenService.resolveUserId(token);
        if (userId == null) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        String studentId = tokenService.resolveStudentId(token);
        if (studentId == null || studentId.isBlank()) {
            studentId = user.getStudentId();
        }
        Identity identity = user.getIdentity();
        return new AuthContext(userId, studentId, identity);
    }

    /**
     * 从 Authorization 头中提取 Bearer token。
     *
     * @param authorizationHeader Authorization 请求头
     * @return 提取后的纯 token 字符串
     */
    public String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "认证令牌缺失");
        }

        String prefix = "Bearer ";
        if (authorizationHeader.startsWith(prefix)) {
            return authorizationHeader.substring(prefix.length()).trim();
        }

        return authorizationHeader.trim();
    }
}

