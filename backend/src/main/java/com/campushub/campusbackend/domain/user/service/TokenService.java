package com.campushub.campusbackend.domain.user.service;

import com.campushub.campusbackend.domain.user.model.User;

/**
 * 令牌服务接口，负责签发、校验和失效处理。
 */
public interface TokenService {

    /**
     * 为用户签发认证令牌。
     *
     * @param user 已认证用户
     * @return 令牌字符串
     */
    String issueToken(User user);

    /**
     * 校验令牌是否有效。
     *
     * @param token 令牌
     * @return true 表示有效
     */
    boolean validateToken(String token);

    /**
     * 解析令牌中的用户ID。
     *
     * @param token 令牌
     * @return 用户ID
     */
    Long resolveUserId(String token);

    /**
     * 解析令牌中的学号。
     *
     * @param token 令牌
     * @return 学号
     */
    String resolveStudentId(String token);

    /**
     * 使令牌失效。
     *
     * @param token 令牌
     */
    void invalidateToken(String token);
}