package com.campushub.campusbackend.support;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateDemandResponse;
import com.campushub.campusbackend.application.content.impl.ContentApplicationServiceImpl;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.dto.response.CreateOrderResponse;
import com.campushub.campusbackend.application.order.impl.OrderApplicationServiceImpl;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.impl.AuthApplicationServiceImpl;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Notification;
import com.campushub.campusbackend.domain.communication.repository.NotificationRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MySQL 集成测试抽象基类。
 * <p>
 * 连接本机 MySQL {@code campushub_test} 数据库，通过 {@code @Sql} 自动建表，
 * 通过 {@code @Transactional} 自动回滚测试数据。
 * <p>
 * 前置条件：本机需运行 MySQL 服务（默认 localhost:3306）。
 * 首次运行会自动创建 {@code campushub_test} 数据库。
 */
@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
@Sql(scripts = "/sql/init-schema-it.sql",
     executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
public abstract class AbstractIntegrationTest {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected AuthApplicationServiceImpl authService;

    @Autowired
    protected ContentApplicationServiceImpl contentService;

    @Autowired
    protected OrderApplicationServiceImpl orderService;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    /**
     * 清空所有表并重置自增计数器。
     */
    protected void truncateAllTables() {
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
        jdbcTemplate.execute("TRUNCATE TABLE notifications");
        jdbcTemplate.execute("TRUNCATE TABLE messages");
        jdbcTemplate.execute("TRUNCATE TABLE conversations");
        jdbcTemplate.execute("TRUNCATE TABLE report_images");
        jdbcTemplate.execute("TRUNCATE TABLE reports");
        jdbcTemplate.execute("TRUNCATE TABLE dispute_images");
        jdbcTemplate.execute("TRUNCATE TABLE dispute_votes");
        jdbcTemplate.execute("TRUNCATE TABLE disputes");
        jdbcTemplate.execute("TRUNCATE TABLE comment_likes");
        jdbcTemplate.execute("TRUNCATE TABLE comments");
        jdbcTemplate.execute("TRUNCATE TABLE credit_records");
        jdbcTemplate.execute("TRUNCATE TABLE credits");
        jdbcTemplate.execute("TRUNCATE TABLE reviews");
        jdbcTemplate.execute("TRUNCATE TABLE order_requests");
        jdbcTemplate.execute("TRUNCATE TABLE orders");
        jdbcTemplate.execute("TRUNCATE TABLE information_likes");
        jdbcTemplate.execute("TRUNCATE TABLE favorites");
        jdbcTemplate.execute("TRUNCATE TABLE content_images");
        jdbcTemplate.execute("TRUNCATE TABLE contents");
        jdbcTemplate.execute("TRUNCATE TABLE images");
        jdbcTemplate.execute("TRUNCATE TABLE users");
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");
    }

    /** 注册用户并返回 userId。 */
    protected Long registerUser(String studentId, String password, String nickname) {
        RegisterRequest req = new RegisterRequest();
        req.setStudentId(studentId);
        req.setPassword(password);
        req.setConfirmPassword(password);
        req.setNickname(nickname);
        req.setCampus("XIANLIN");
        RegisterResponse res = authService.register(req);
        assertNotNull(res.getUserId());
        return Long.parseLong(res.getUserId());
    }

    /** 发布需求并返回 demandId。 */
    protected Long publishDemand(Long userId, BigDecimal reward) {
        CreateDemandRequest req = new CreateDemandRequest();
        req.setTitle("测试需求");
        req.setDescription("集成测试需求描述");
        req.setLocation("测试地点");
        req.setReward(reward);
        req.setDeadline(LocalDateTime.now().plusDays(7));
        req.setIsNeedAgree(false);
        req.setCampus("XIANLIN");
        CreateDemandResponse res = contentService.publishDemand(userId, req);
        assertNotNull(res.getContentId());
        return res.getContentId();
    }

    /** 接单（直接接单模式）并返回 orderId。 */
    protected Long createOrder(Long userId, Long demandId) {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setDemandId(demandId);
        CreateOrderResponse res = orderService.createOrder(userId, req);
        assertNotNull(res.getOrderId());
        assertEquals(demandId, res.getDemandId());
        assertEquals("IN_PROGRESS", res.getStatus());
        return res.getOrderId();
    }

    /** 将用户提升为管理员。 */
    protected void promoteToAdmin(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在: " + userId));
        user.setIdentity(Identity.ADMIN);
        userRepository.save(user);
    }

    /** 断言指定用户收到了匹配标题和关联 ID 的通知。 */
    protected void assertNotificationExists(Long userId, MessageType type, String title, Long relatedId) {
        List<Notification> notifications = notificationRepository.findByRecipientId(userId, type, null, 1, 100);
        boolean found = notifications.stream()
            .anyMatch(n -> title.equals(n.getTitle())
                && (relatedId == null || relatedId.equals(n.getRelatedId())));
        assertTrue(found,
            String.format("应存在通知: userId=%d, type=%s, title=\"%s\", relatedId=%s",
                userId, type, title, relatedId));
    }
}
