package com.campushub.campusbackend.domain.user.service;

import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 认证领域服务。
 */
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final TokenService tokenService;

    /**
     * 创建认证领域服务。
     *
     * @param userRepository 用户仓储
     * @param passwordService 密码服务
     * @param tokenService 令牌服务
     */
    public AuthService(UserRepository userRepository, PasswordService passwordService, TokenService tokenService) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.passwordService = Objects.requireNonNull(passwordService, "passwordService cannot be null");
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService cannot be null");
    }

    /**
     * 注册用户。
     *
     * @param studentId 学号
     * @param rawPassword 原始密码
     * @param nickname 昵称
     * @param campus 校区
     * @return 已注册用户
     */
    public User register(String studentId, String rawPassword, String nickname, Campus campus) {
        String safeStudentId = requireNonBlank(studentId, "studentId");
        String safePassword = requireNonBlank(rawPassword, "rawPassword");
        String safeNickname = requireNonBlank(nickname, "nickname");
        Objects.requireNonNull(campus, "campus cannot be null");

        if (userRepository.existsByStudentId(safeStudentId)) {
            throw new BusinessException(ErrorCode.AUTH_STUDENT_ID_EXISTS);
        }

        User newUser = new User();
        newUser.setStudentId(safeStudentId);
        newUser.setPasswordHash(passwordService.encode(safePassword));
        newUser.setNickname(safeNickname);
        newUser.setCampus(campus);
        newUser.setRegistrationDate(LocalDateTime.now());

        return userRepository.save(newUser);
    }

    /**
     * 登录。
     *
     * @param studentId 学号
     * @param rawPassword 原始密码
     * @return 登录结果（用户 + token）
     */
    public LoginResult login(String studentId, String rawPassword) {
        String safeStudentId = requireNonBlank(studentId, "studentId");
        String safePassword = requireNonBlank(rawPassword, "rawPassword");

        User user = userRepository.findByStudentId(safeStudentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_LOGIN_FAILED));

        if (!passwordService.matches(safePassword, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_LOGIN_FAILED);
        }

        if (!user.canLogin()) {
            if (user.getStatus() == com.campushub.campusbackend.domain.user.enums.UserStatus.BANNED) {
                throw new BusinessException(ErrorCode.USER_BANNED);
            }
            throw new BusinessException(ErrorCode.USER_LOCKED);
        }

        user.recordLogin(LocalDateTime.now());
        User savedUser = userRepository.save(user);

        String token = tokenService.issueToken(savedUser);

        return new LoginResult(savedUser, token);
    }

    /**
     * 退出登录。
     *
     * @param token 登录令牌
     */
    public void logout(String token) {
        invalidateToken(token);
    }

    /**
     * 使令牌失效。
     *
     * @param token 登录令牌
     */
    public void invalidateToken(String token) {
        String safeToken = requireNonBlank(token, "token");
        tokenService.invalidateToken(safeToken);
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value.trim();
    }
}
