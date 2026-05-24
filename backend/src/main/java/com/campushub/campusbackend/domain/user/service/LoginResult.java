package com.campushub.campusbackend.domain.user.service;

import com.campushub.campusbackend.domain.user.model.User;
import java.util.Objects;

/**
 * 登录结果对象。
 */
public class LoginResult {
    private final User user;
    private final String token;

    /**
     * 创建登录结果。
     *
     * @param user 已认证用户
     * @param token 令牌字符串
     */
    public LoginResult(User user, String token) {
        this.user = Objects.requireNonNull(user, "user cannot be null");
        this.token = Objects.requireNonNull(token, "token cannot be null");
    }

    public User getUser() {
        return user;
    }

    public String getToken() {
        return token;
    }
}
