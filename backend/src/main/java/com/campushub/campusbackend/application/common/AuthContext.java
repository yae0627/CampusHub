package com.campushub.campusbackend.application.common;

import com.campushub.campusbackend.domain.user.enums.Identity;

/**
 * 认证上下文，封装当前用户信息。
 */
public class AuthContext {
    private final Long userId;
    private final String studentId;
    private final Identity identity;

    /**
     * 创建认证上下文。
     *
     * @param userId 用户ID
     * @param studentId 学号
     * @param identity 用户身份
     */
    public AuthContext(Long userId, String studentId, Identity identity) {
        this.userId = userId;
        this.studentId = studentId;
        this.identity = identity;
    }

    public Long getUserId() {
        return userId;
    }

    public String getStudentId() {
        return studentId;
    }

    public Identity getIdentity() {
        return identity;
    }
}

