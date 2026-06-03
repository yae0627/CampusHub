package com.campushub.campusbackend.infrastructure.user.security;

import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.service.TokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 基于 JWT 的令牌服务实现。
 */
@Component
public class JwtTokenService implements TokenService {
    private static final int MIN_SECRET_LENGTH = 32;

    private final Key signingKey;
    private final long expirationSeconds;
    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    /**
     * 构造 JWT 令牌服务。
     *
     * @param secret           用于签名 JWT 的密钥字符串，长度至少为 32 个字符
     * @param expirationSeconds JWT 过期时间（秒），必须大于 0
     * @throws IllegalArgumentException 如果 secret 长度不足 32 或 expirationSeconds 不大于 0
     */
    public JwtTokenService(
        @Value("${app.security.jwt.secret}") String secret,
        @Value("${app.security.jwt.expiration-seconds:7200}") long expirationSeconds
    ) {
        String safeSecret = Objects.requireNonNull(secret, "jwt secret cannot be null").trim();
        if (safeSecret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalArgumentException("jwt secret length must be at least 32 characters");
        }
        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("jwt expiration-seconds must be greater than 0");
        }

        this.signingKey = Keys.hmacShaKeyFor(safeSecret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = expirationSeconds;
    }

    @Override
    public String issueToken(User user) {
        Objects.requireNonNull(user, "user cannot be null");
        if (user.getStudentId() == null || user.getStudentId().isBlank()) {
            throw new IllegalArgumentException("studentId cannot be blank");
        }

        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expirationSeconds);

        return Jwts.builder()
            .subject(user.getStudentId())
            .claim("userId", user.getUserId())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(signingKey)
            .compact();
    }

    @Override
    public boolean validateToken(String token) {
        String safeToken = requireNonBlank(token);
        // 惰性清理已过期的撤销条目
        revokedTokens.entrySet().removeIf(e -> e.getValue().isBefore(Instant.now()));
        if (revokedTokens.containsKey(safeToken)) {
            return false;
        }

        try {
            Claims claims = Jwts.parser().verifyWith((javax.crypto.SecretKey) signingKey).build()
                .parseSignedClaims(safeToken).getPayload();
            return claims.getExpiration() != null && claims.getExpiration().after(new Date());
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public Long resolveUserId(String token) {
        Claims claims = parseClaims(requireNonBlank(token));
        Object userId = claims.get("userId");
        if (userId instanceof Number number) {
            return number.longValue();
        }
        if (userId instanceof String value && !value.isBlank()) {
            return Long.valueOf(value);
        }
        return null;
    }

    @Override
    public String resolveStudentId(String token) {
        Claims claims = parseClaims(requireNonBlank(token));
        return claims.getSubject();
    }

    @Override
    public void invalidateToken(String token) {
        String key = requireNonBlank(token);
        revokedTokens.put(key, Instant.now().plusSeconds(expirationSeconds));
    }

    /**
     * 解析 JWT 令牌并提取 Claims。
     *
     * @param token JWT 令牌字符串
     * @return 解析后的 Claims 对象
     */
    private Claims parseClaims(String token) {
        return Jwts.parser().verifyWith((javax.crypto.SecretKey) signingKey).build()
            .parseSignedClaims(token).getPayload();
    }

    /**
     * 校验令牌不为 null 且不为空白，返回去除首尾空白后的值。
     *
     * @param value 待校验的令牌字符串
     * @return 去除首尾空白后的令牌字符串
     * @throws IllegalArgumentException 如果 value 为 null 或空白
     */
    private String requireNonBlank(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("token cannot be blank");
        }
        return value.trim();
    }
}