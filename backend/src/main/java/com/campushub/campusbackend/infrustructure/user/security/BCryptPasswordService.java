package com.campushub.campusbackend.infrustructure.user.security;

import com.campushub.campusbackend.domain.user.service.PasswordService;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 基于 BCrypt 的密码服务实现。
 */
@Component
public class BCryptPasswordService implements PasswordService {
    private final PasswordEncoder passwordEncoder;

    /**
     * 构造 BCrypt 密码服务。
     *
     * @param passwordEncoder Spring Security 的密码编码器，不可为 null
     */
    public BCryptPasswordService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder cannot be null");
    }

    /**
     * 使用 BCrypt 算法对明文密码进行编码。
     *
     * @param rawPassword 明文密码
     * @return 编码后的密文密码
     */
    @Override
    public String encode(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    /**
     * 校验明文密码是否与 BCrypt 编码后的密码匹配。
     *
     * @param rawPassword     明文密码
     * @param encodedPassword BCrypt 编码后的密文密码
     * @return 若匹配返回 true，否则返回 false
     */
    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
}