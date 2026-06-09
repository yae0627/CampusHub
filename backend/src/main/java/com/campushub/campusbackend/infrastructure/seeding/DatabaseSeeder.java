package com.campushub.campusbackend.infrastructure.seeding;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.application.comment.impl.CommentApplicationServiceImpl;
import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateInformationResponse;
import com.campushub.campusbackend.application.content.impl.ContentApplicationServiceImpl;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.impl.AuthApplicationServiceImpl;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.util.List;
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

    private final AuthApplicationServiceImpl authService;
    private final UserRepository userRepository;
    private final CreditRepository creditRepository;
    private final ContentApplicationServiceImpl contentService;
    private final CommentApplicationServiceImpl commentService;

    public DatabaseSeeder(AuthApplicationServiceImpl authService,
                          UserRepository userRepository,
                          CreditRepository creditRepository,
                          ContentApplicationServiceImpl contentService,
                          CommentApplicationServiceImpl commentService) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.creditRepository = creditRepository;
        this.contentService = contentService;
        this.commentService = commentService;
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

    // ==================== 资讯 + 评论 ====================

    /**
     * 发布 3 条资讯并附加评论，覆盖：
     * <ul>
     *   <li>对内容本身评论（顶级评论）</li>
     *   <li>对评论进行评论（回复）</li>
     *   <li>不同标签的资讯（CAMPUS_NEWS, ACTIVITY_NOTICE, LEARNING_MATERIAL）</li>
     * </ul>
     */
    public void seedContent(SeedDataSet data) {
        // 1. PremiumUser 发布校园活动通知
        CreateInformationRequest info1 = new CreateInformationRequest();
        info1.setTitle("校园文化节活动通知");
        info1.setDescription("本学期校园文化节将于6月15日（周日）在图书馆前广场举行。"
                + "届时将有社团展演、美食摊位、趣味游戏等活动，欢迎全校师生参加！"
                + "参加者请提前在系统中报名。");
        info1.setTags(List.of("CAMPUS_NEWS", "ACTIVITY_NOTICE"));

        CreateInformationResponse res1 = contentService.publishInformation(data.premiumUserId, info1);
        data.infoCampusEventId = res1.getContentId();
        log.info("资讯1已创建: id={}, title={}", data.infoCampusEventId, res1.getTitle());

        // --- 评论：NormalUserB 顶级评论 → PremiumUser 回复 ---
        CreateCommentRequest c1 = new CreateCommentRequest();
        c1.setTargetId(data.infoCampusEventId);
        c1.setTargetType("CONTENT");
        c1.setText("活动很有意义，一定参加！期待美食摊位 🎉");

        CreateCommentResponse cr1 = commentService.createComment(data.normalUserIdB, c1);
        data.commentOnEventId = cr1.getCommentId();

        CreateCommentRequest reply1 = new CreateCommentRequest();
        reply1.setTargetId(data.infoCampusEventId);
        reply1.setTargetType("CONTENT");
        reply1.setParentCommentId(data.commentOnEventId);
        reply1.setText("欢迎参加！记得提前在系统报名哦，前100名还有小礼品。");

        CreateCommentResponse crReply = commentService.createComment(data.premiumUserId, reply1);
        data.replyToEventId = crReply.getCommentId();

        // --- 评论：NormalUserA 另一条顶级评论 ---
        CreateCommentRequest c2 = new CreateCommentRequest();
        c2.setTargetId(data.infoCampusEventId);
        c2.setTargetType("CONTENT");
        c2.setText("请问还需要志愿者吗？我可以帮忙布置场地。");

        CreateCommentResponse cr2 = commentService.createComment(data.normalUserIdA, c2);
        data.commentVolunteerId = cr2.getCommentId();

        log.info("资讯1评论完成: topLevel={}, reply={}, volunteer={}",
                data.commentOnEventId, data.replyToEventId, data.commentVolunteerId);

        // 2. NormalUserA 发布二手教材转让
        CreateInformationRequest info2 = new CreateInformationRequest();
        info2.setTitle("二手教材转让 - 计算机科学系列");
        info2.setDescription("毕业清仓，数据结构（严蔚敏版）、操作系统概念、计算机网络自顶向下，"
                + "三本打包50元，保存完好，有少量笔记。有意者私聊。");
        info2.setTags(List.of("LEARNING_MATERIAL"));

        CreateInformationResponse res2 = contentService.publishInformation(data.normalUserIdA, info2);
        data.infoTextbookId = res2.getContentId();
        log.info("资讯2已创建: id={}, title={}", data.infoTextbookId, res2.getTitle());

        // --- 评论：PremiumUser 询问 ---
        CreateCommentRequest c3 = new CreateCommentRequest();
        c3.setTargetId(data.infoTextbookId);
        c3.setTargetType("CONTENT");
        c3.setText("数据结构那本还在吗？我想单独买这一本。");

        CreateCommentResponse cr3 = commentService.createComment(data.premiumUserId, c3);
        data.commentOnTextbookId = cr3.getCommentId();

        log.info("资讯2评论完成: comment={}", data.commentOnTextbookId);

        // 3. AdminUser 发布官方通知（无评论，展示零评论的资讯）
        CreateInformationRequest info3 = new CreateInformationRequest();
        info3.setTitle("关于校园网络维护的通知");
        info3.setDescription("接网络中心通知，6月12日凌晨2:00-6:00将进行核心交换机升级，"
                + "届时校园网将中断约4小时，请各位师生提前做好准备。");
        info3.setTags(List.of("CAMPUS_NEWS"));

        CreateInformationResponse res3 = contentService.publishInformation(data.adminUserId, info3);
        data.infoNetworkMaintenanceId = res3.getContentId();
        log.info("资讯3已创建: id={}, title={}", data.infoNetworkMaintenanceId, res3.getTitle());

        log.info("种子内容初始化完成: info1={}, info2={}, info3={}",
                data.infoCampusEventId, data.infoTextbookId, data.infoNetworkMaintenanceId);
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
