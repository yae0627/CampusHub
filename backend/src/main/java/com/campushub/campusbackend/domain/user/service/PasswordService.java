package com.campushub.campusbackend.domain.user.service;

/**
 * 密码领域服务，负责密码加密与校验。
 */
public interface PasswordService {

    /**
     * 对原始密码进行加密。
     *
     * @param rawPassword 原始密码
     * @return 加密后的密码摘要
     */
    String encode(String rawPassword);

    /**
     * 校验原始密码与加密结果是否匹配。
     *
     * @param rawPassword 原始密码
     * @param encodedPassword 已加密密码
     * @return true 表示匹配
     */
    boolean matches(String rawPassword, String encodedPassword);
}