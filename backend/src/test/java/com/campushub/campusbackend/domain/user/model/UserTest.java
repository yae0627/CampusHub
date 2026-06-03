package com.campushub.campusbackend.domain.user.model;

import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 用户领域模型单元测试。
 * <p>
 * 测试对象：{@link User}，用户聚合根，负责维护用户基础属性与账户生命周期业务规则。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>对象初始化：无参构造、有参构造，验证默认值与字段合法性</li>
 *   <li>资料更新：updateProfile 方法在不同参数场景下的行为（部分/全部更新、null值处理）</li>
 *   <li>密码变更：changePassword 方法，验证新密码哈希的合法性与时间戳更新</li>
 *   <li>登录记录：recordLogin 方法，验证登录时间、最后登录日期更新</li>
 *   <li>账户注销：deactivateAccount 方法，验证状态转为DEACTIVATED</li>
 *   <li>身份变更：changeIdentity 方法，验证身份切换的合法性</li>
 *   <li>状态变更：changeStatus 方法，验证各状态间的转移</li>
 *   <li>权限判断：canLogin、canPublishContent、canAcceptOrder、canComment 在不同状态下的返回值</li>
 *   <li>非法值校验：null、空白字符串输入的异常处理</li>
 * </ul>
 */
class UserTest {

    // === 构造方法测试 ===

    @Test
    void defaultConstructor_shouldInitializeWithDefaults() {
        User user = new User();

        assertNotNull(user.getRegistrationDate());
        assertNotNull(user.getUpdatedDate());
        assertEquals(Identity.NORMAL, user.getIdentity());
        assertEquals(UserStatus.NORMAL, user.getStatus());
    }

    @Test
    void fullConstructor_shouldInitializeWithProvidedValues() {
        LocalDateTime now = LocalDateTime.now();
        User user = new User(
            1L,
            "hashed_password",
            "TestUser",
            Campus.XIANLIN,
            "123456789",
            "user@test.com",
            "http://avatar.url",
            now.minusDays(30),
            now.minusHours(1),
            now,
            Identity.NORMAL,
            UserStatus.NORMAL
        );

        assertEquals(1L, user.getUserId());
        assertEquals("hashed_password", user.getPasswordHash());
        assertEquals("TestUser", user.getNickname());
        assertEquals(Campus.XIANLIN, user.getCampus());
        assertEquals("123456789", user.getStudentId());
        assertEquals("user@test.com", user.getEmail());
        assertEquals("http://avatar.url", user.getAvatarUrl());
        assertEquals(Identity.NORMAL, user.getIdentity());
        assertEquals(UserStatus.NORMAL, user.getStatus());
    }

    @Test
    void fullConstructor_nullRegistrationDate_shouldUseNow() {
        User user = new User(1L, "pwd", "nick", Campus.XIANLIN, "123456789", "email", "url", null, null, null, null, null);
        assertNotNull(user.getRegistrationDate());
    }

    @Test
    void fullConstructor_nullIdentity_shouldDefaultToNormal() {
        User user = new User(1L, "pwd", "nick", Campus.XIANLIN, "123456789", "email", "url", null, null, null, null, null);
        assertEquals(Identity.NORMAL, user.getIdentity());
    }

    @Test
    void fullConstructor_nullStatus_shouldDefaultToNormal() {
        User user = new User(1L, "pwd", "nick", Campus.XIANLIN, "123456789", "email", "url", null, null, null, null, null);
        assertEquals(UserStatus.NORMAL, user.getStatus());
    }

    @Test
    void fullConstructor_blankPassword_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            new User(1L, "", "nick", Campus.XIANLIN, "123456789", "email", "url", null, null, null, null, null)
        );
    }

    @Test
    void fullConstructor_blankNickname_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            new User(1L, "pwd", "  ", Campus.XIANLIN, "123456789", "email", "url", null, null, null, null, null)
        );
    }

    @Test
    void fullConstructor_nullCampus_shouldThrow() {
        assertThrows(NullPointerException.class, () ->
            new User(1L, "pwd", "nick", null, "123456789", "email", "url", null, null, null, null, null)
        );
    }

    // === updateProfile 测试 ===

    @Test
    void updateProfile_allFieldsProvided_shouldUpdateAll() {
        User user = new User();
        user.setNickname("OldNick");
        user.setCampus(Campus.XIANLIN);

        user.updateProfile("NewNick", Campus.XIANLIN, "newemail@test.com");

        assertEquals("NewNick", user.getNickname());
        assertEquals(Campus.XIANLIN, user.getCampus());
        assertEquals("newemail@test.com", user.getEmail());
    }

    @Test
    void updateProfile_nicknameBlank_shouldKeepOld() {
        User user = new User();
        user.setNickname("OldNick");
        user.updateProfile("  ", Campus.XIANLIN, "new@test.com");

        assertEquals("OldNick", user.getNickname());
    }

    @Test
    void updateProfile_nicknameNull_shouldKeepOld() {
        User user = new User();
        user.setNickname("OldNick");
        user.updateProfile(null, Campus.XIANLIN, "new@test.com");

        assertEquals("OldNick", user.getNickname());
    }

    @Test
    void updateProfile_campusNull_shouldKeepOld() {
        User user = new User();
        user.setCampus(Campus.XIANLIN);
        user.updateProfile("NewNick", null, "new@test.com");

        assertEquals(Campus.XIANLIN, user.getCampus());
    }

    @Test
    void updateProfile_emailNull_shouldAllowNull() {
        User user = new User();
        user.setEmail("old@test.com");
        user.updateProfile("NewNick", Campus.XIANLIN, null);

        assertNull(user.getEmail());
    }

    // === changePassword 测试 ===

    @Test
    void changePassword_validHash_shouldUpdate() {
        User user = new User();
        user.setPasswordHash("old_hash");
        LocalDateTime beforeUpdate = user.getUpdatedDate();

        user.changePassword("new_hash");

        assertEquals("new_hash", user.getPasswordHash());
        assertTrue(user.getUpdatedDate().isAfter(beforeUpdate) || user.getUpdatedDate().isEqual(beforeUpdate));
    }

    @Test
    void changePassword_blankHash_shouldThrow() {
        User user = new User();
        assertThrows(IllegalArgumentException.class, () -> user.changePassword(""));
    }

    @Test
    void changePassword_nullHash_shouldThrow() {
        User user = new User();
        assertThrows(IllegalArgumentException.class, () -> user.changePassword(null));
    }

    // === recordLogin 测试 ===

    @Test
    void recordLogin_withTime_shouldUpdateLastLoginDate() {
        User user = new User();
        LocalDateTime loginTime = LocalDateTime.now().minusHours(1);

        user.recordLogin(loginTime);

        assertEquals(loginTime, user.getLastLoginDate());
    }

    @Test
    void recordLogin_null_shouldUseNow() {
        User user = new User();
        LocalDateTime before = LocalDateTime.now();

        user.recordLogin(null);

        LocalDateTime after = LocalDateTime.now();
        assertNotNull(user.getLastLoginDate());
        assertTrue(user.getLastLoginDate().isAfter(before.minusSeconds(1)));
        assertTrue(user.getLastLoginDate().isBefore(after.plusSeconds(1)));
    }

    // === deactivateAccount 测试 ===

    @Test
    void deactivateAccount_shouldChangeStatusToDeactivated() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);

        user.deactivateAccount();

        assertEquals(UserStatus.DEACTIVATED, user.getStatus());
    }

    // === changeIdentity 测试 ===

    @Test
    void changeIdentity_validIdentity_shouldUpdate() {
        User user = new User();
        user.setIdentity(Identity.NORMAL);

        user.changeIdentity(Identity.ADMIN);

        assertEquals(Identity.ADMIN, user.getIdentity());
    }

    @Test
    void changeIdentity_nullIdentity_shouldThrow() {
        User user = new User();
        assertThrows(NullPointerException.class, () -> user.changeIdentity(null));
    }

    // === changeStatus 测试 ===

    @Test
    void changeStatus_validStatus_shouldUpdate() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);

        user.changeStatus(UserStatus.BANNED);

        assertEquals(UserStatus.BANNED, user.getStatus());
    }

    @Test
    void changeStatus_nullStatus_shouldThrow() {
        User user = new User();
        assertThrows(NullPointerException.class, () -> user.changeStatus(null));
    }

    @Test
    void changeStatus_fromNormalToBanned_shouldTransition() {
        User user = new User();
        assertEquals(UserStatus.NORMAL, user.getStatus());

        user.changeStatus(UserStatus.BANNED);

        assertEquals(UserStatus.BANNED, user.getStatus());
        assertFalse(user.canLogin());
        assertFalse(user.canPublishContent());
    }

    // === canLogin 测试 ===

    @Test
    void canLogin_statusNormal_shouldReturnTrue() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);

        assertTrue(user.canLogin());
    }

    @Test
    void canLogin_statusLocked_shouldReturnTrue() {
        User user = new User();
        user.setStatus(UserStatus.LOCKED);

        assertTrue(user.canLogin());
    }

    @Test
    void canLogin_statusBanned_shouldReturnFalse() {
        User user = new User();
        user.setStatus(UserStatus.BANNED);

        assertFalse(user.canLogin());
    }

    @Test
    void canLogin_statusDeactivated_shouldReturnFalse() {
        User user = new User();
        user.setStatus(UserStatus.DEACTIVATED);

        assertFalse(user.canLogin());
    }

    // === canPublishContent 测试 ===

    @Test
    void canPublishContent_statusNormal_shouldReturnTrue() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);

        assertTrue(user.canPublishContent());
    }

    @Test
    void canPublishContent_statusLocked_shouldReturnFalse() {
        User user = new User();
        user.setStatus(UserStatus.LOCKED);

        assertFalse(user.canPublishContent());
    }

    @Test
    void canPublishContent_statusBanned_shouldReturnFalse() {
        User user = new User();
        user.setStatus(UserStatus.BANNED);

        assertFalse(user.canPublishContent());
    }

    // === canAcceptOrder 测试 ===

    @Test
    void canAcceptOrder_statusNormal_shouldReturnTrue() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);

        assertTrue(user.canAcceptOrder());
    }

    @Test
    void canAcceptOrder_statusNotNormal_shouldReturnFalse() {
        User user = new User();
        user.setStatus(UserStatus.BANNED);

        assertFalse(user.canAcceptOrder());
    }

    // === canComment 测试 ===

    @Test
    void canComment_statusNormal_shouldReturnTrue() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);

        assertTrue(user.canComment());
    }

    @Test
    void canComment_statusLocked_shouldReturnFalse() {
        User user = new User();
        user.setStatus(UserStatus.LOCKED);

        assertFalse(user.canComment());
    }

    // === 时间戳更新测试 ===

    @Test
    void updateProfile_shouldUpdateTimestamp() {
        User user = new User();
        LocalDateTime beforeUpdate = user.getUpdatedDate();

        user.updateProfile("NewNick", user.getCampus(), user.getEmail());

        assertTrue(user.getUpdatedDate().isAfter(beforeUpdate) || user.getUpdatedDate().isEqual(beforeUpdate));
    }

    @Test
    void changePassword_shouldUpdateTimestamp() {
        User user = new User();
        LocalDateTime beforeUpdate = user.getUpdatedDate();

        user.changePassword("new_hash");

        assertTrue(user.getUpdatedDate().isAfter(beforeUpdate) || user.getUpdatedDate().isEqual(beforeUpdate));
    }
}
