package com.campushub.campusbackend.infrastructure.seeding;

import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.service.AuthApplicationService;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 种子数据写入器，用于前后端联调时初始化数据库。
 * <p>
 * 通过应用服务创建用户和内容，保证密码正确哈希、计数器正确更新。
 * 用户支持幂等（按学号去重），内容每次重建（联调前通过 init-schema.sql 清库）。
 */
@Component
public class DatabaseSeeder {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private final AuthApplicationService authService;
    private final UserRepository userRepository;
    private final CreditRepository creditRepository;

    public DatabaseSeeder(AuthApplicationService authService,
                          UserRepository userRepository,
                          CreditRepository creditRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.creditRepository = creditRepository;
    }

    // ==================== 用户 ====================

    /**
     * 创建 5 个种子用户，身份与信用严格对应。
     * 已存在的用户会跳过，保证幂等。
     */
    public SeedDataSet seedUsers() {
        SeedDataSet data = new SeedDataSet();

        data.premiumUserId = seedUser("202600201", "Pass123!", "PremiumUser",
                Identity.PREMIUM, UserStatus.NORMAL, 95.0, CreditLevel.HIGH);

        data.normalUserIdA = seedUser("202600202", "Pass123!", "NormalUserA",
                Identity.NORMAL, UserStatus.NORMAL, 80.0, CreditLevel.MEDIUM);

        data.normalUserIdB = seedUser("202600203", "Pass123!", "NormalUserB",
                Identity.NORMAL, UserStatus.NORMAL, 75.0, CreditLevel.MEDIUM);

        data.poorUserId = seedUser("202600204", "Pass123!", "PoorUser",
                Identity.POOR, UserStatus.LOCKED, 45.0, CreditLevel.LOW);

        data.adminUserId = seedUser("202600205", "Pass123!", "AdminUser",
                Identity.ADMIN, UserStatus.NORMAL, 80.0, CreditLevel.MEDIUM);

        log.info("种子用户初始化完成: premium={}, normalA={}, normalB={}, poor={}, admin={}",
                data.premiumUserId, data.normalUserIdA, data.normalUserIdB,
                data.poorUserId, data.adminUserId);

        return data;
    }

    // ==================== 内部辅助 ====================

    private Long seedUser(String studentId, String password, String nickname,
                          Identity identity, UserStatus status,
                          double creditScore, CreditLevel expectedLevel) {
        if (userRepository.existsByStudentId(studentId)) {
            User existing = userRepository.findByStudentId(studentId).orElseThrow();
            log.info("用户已存在，跳过: {} (id={})", studentId, existing.getUserId());

            setUserIdentity(existing.getUserId(), identity, status);
            setCreditScore(existing.getUserId(), creditScore, expectedLevel);
            return existing.getUserId();
        }

        Long userId = registerUser(studentId, password, nickname);
        setUserIdentity(userId, identity, status);
        setCreditScore(userId, creditScore, expectedLevel);

        log.info("种子用户已创建: {} (id={}, identity={}, score={})",
                studentId, userId, identity, creditScore);
        return userId;
    }

    private Long registerUser(String studentId, String password, String nickname) {
        RegisterRequest req = new RegisterRequest();
        req.setStudentId(studentId);
        req.setPassword(password);
        req.setConfirmPassword(password);
        req.setNickname(nickname);
        req.setCampus("XIANLIN");
        RegisterResponse res = authService.register(req);
        return Long.parseLong(res.getUserId());
    }

    private void setUserIdentity(Long userId, Identity identity, UserStatus status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: " + userId));
        user.setIdentity(identity);
        user.setStatus(status);
        userRepository.save(user);
    }

    private void setCreditScore(Long userId, double score, CreditLevel expectedLevel) {
        Credit credit = creditRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("信用记录不存在: " + userId));
        credit.setCreditScore(score);
        creditRepository.save(credit);
    }
}
