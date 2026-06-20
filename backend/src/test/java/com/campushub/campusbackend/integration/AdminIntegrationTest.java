package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.service.CreditApplicationService;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserStatusRequest;
import com.campushub.campusbackend.application.user.impl.UserAdminApplicationServiceImpl;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 管理员操作集成测试：封禁/解封、BAN降级、用户列表。
 */
@Tag("integration-test")
class AdminIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserAdminApplicationServiceImpl adminService;

    @Autowired
    private CreditApplicationService creditService;

    // === BAN / UNBAN + 信用重置 ===

    @Test
    @DisplayName("管理员BAN用户 → 信用分重置为30 → UNBAN → 信用分重置为70")
    void adminBanAndUnban_shouldResetCreditScore() {
        Long userId = registerUser("202600201", "Password123!", "BanTarget");
        Long adminId = registerUser("202600299", "Admin999!", "BanAdmin");
        promoteToAdmin(adminId);

        UpdateUserStatusRequest banReq = new UpdateUserStatusRequest();
        banReq.setStatus(UserStatus.BANNED);
        banReq.setReason("违规操作");
        adminService.updateUserStatus(userId, banReq, adminId);

        User user = userRepository.findById(userId).orElseThrow();
        assertEquals(UserStatus.BANNED, user.getStatus());

        CreditResponse credit = creditService.getUserCredit(userId);
        assertEquals(30.0, credit.getCreditScore().doubleValue(), 0.01);

        UpdateUserStatusRequest unbanReq = new UpdateUserStatusRequest();
        unbanReq.setStatus(UserStatus.NORMAL);
        unbanReq.setReason("解除处罚");
        adminService.updateUserStatus(userId, unbanReq, adminId);

        User userAfter = userRepository.findById(userId).orElseThrow();
        assertEquals(UserStatus.NORMAL, userAfter.getStatus());

        CreditResponse creditAfter = creditService.getUserCredit(userId);
        assertEquals(70.0, creditAfter.getCreditScore().doubleValue(), 0.01);
    }

    // === BAN 降级 ===

    @Test
    @DisplayName("BAN降级：有活跃订单时BAN → LOCKED + pendingBAN")
    void banWithActiveOrders_shouldDowngradeToLocked() {
        Long userAId = registerUser("202600211", "Password123!", "BanDwngA");
        Long userBId = registerUser("202600212", "Password456!", "BanDwngB");
        Long adminId = registerUser("202600298", "Admin999!", "BanDwngAdmin");
        promoteToAdmin(adminId);

        Long orderId = createOrder(userBId, publishDemand(userAId, BigDecimal.valueOf(50)));

        UpdateUserStatusRequest banReq = new UpdateUserStatusRequest();
        banReq.setStatus(UserStatus.BANNED);
        banReq.setReason("违规");
        adminService.updateUserStatus(userBId, banReq, adminId);

        User userB = userRepository.findById(userBId).orElseThrow();
        assertEquals(UserStatus.LOCKED, userB.getStatus(), "有活跃订单时应降级为LOCKED");
        assertEquals(UserStatus.BANNED, userB.getPendingStatus(), "应设置pendingStatus为BANNED");

        // 订单完成后 pendingStatus 保留
        orderService.completeOrder(userAId, orderId);
        orderService.completeOrder(userBId, orderId);
        User userBCheck = userRepository.findById(userBId).orElseThrow();
        assertNotNull(userBCheck.getPendingStatus(), "pendingStatus应在订单完成后保留");
    }

    // === 管理员列表 ===

    @Test
    @DisplayName("管理员查看用户列表 → 可正常分页")
    void adminListUsers_shouldReturnPaginated() {
        Long adminId = registerUser("202600299", "Admin999!", "ListAdmin");
        promoteToAdmin(adminId);

        registerUser("202600221", "Password1!", "User1");
        registerUser("202600222", "Password2!", "User2");

        var query = new com.campushub.campusbackend.application.user.dto.request.AdminUserListQuery();
        var page = adminService.listUsers(query, adminId);

        assertNotNull(page);
        assertTrue(page.getTotal() >= 3);
    }

    // === 非管理员拒绝 ===

    @Test
    @DisplayName("非管理员操作 → 拒绝")
    void nonAdmin_shouldBeDenied() {
        Long normalUserId = registerUser("202600231", "Password123!", "NormalUser");

        UpdateUserStatusRequest req = new UpdateUserStatusRequest();
        req.setStatus(UserStatus.BANNED);
        req.setReason("test");

        BusinessException ex = assertThrows(BusinessException.class,
            () -> adminService.updateUserStatus(normalUserId, req, normalUserId));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }
}
