package com.campushub.campusbackend.domain.user.service;

import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 用户身份认证服务单元测试。
 * <p>
 * 测试对象：{@link AuthService}，核心方法包括register（注册）、login（登录）、
 * issueToken（令牌颁发）等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>正常注册流程：学号唯一性检验、密码加密、用户保存</li>
 *   <li>异常场景：学号已存在、学号/密码格式非法、字段为null/空</li>
 *   <li>登录流程：学号查询、密码验证、令牌颁发、最后登录时间更新</li>
 *   <li>边界条件：重复登录、无效凭证、账户被禁用/锁定</li>
 * </ul>
 * <p>
 * 依赖Mock：UserRepository（用户数据访问）、PasswordService（密码加密/验证）、
 * TokenService（令牌管理）。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TokenService tokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordService, tokenService);
    }

    // === register ===

    @Test
    void register_success_shouldSaveUser() {
        when(userRepository.existsByStudentId("123456789")).thenReturn(false);
        when(passwordService.encode("Password1!")).thenReturn("hashed");
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setUserId(1L);
            return user;
        }).when(userRepository).save(any(User.class));

        User result = authService.register("123456789", "Password1!", "TestUser", Campus.XIANLIN);

        assertNotNull(result);
        assertEquals(1L, result.getUserId());
        verify(userRepository).existsByStudentId("123456789");
        verify(passwordService).encode("Password1!");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateStudentId_shouldThrow() {
        when(userRepository.existsByStudentId("123456789")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authService.register("123456789", "Password1!", "User", Campus.XIANLIN));
        assertEquals(ErrorCode.AUTH_STUDENT_ID_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void register_blankStudentId_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            authService.register("", "Password1!", "User", Campus.XIANLIN));
        assertThrows(IllegalArgumentException.class, () ->
            authService.register(null, "Password1!", "User", Campus.XIANLIN));
    }

    @Test
    void register_blankPassword_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            authService.register("123456789", "", "User", Campus.XIANLIN));
    }

    @Test
    void register_nullCampus_shouldThrow() {
        assertThrows(NullPointerException.class, () ->
            authService.register("123456789", "Password1!", "User", null));
    }

    // === login ===

    @Test
    void login_success_shouldReturnLoginResult() {
        User user = createUser(1L);
        when(userRepository.findByStudentId("123456789")).thenReturn(Optional.of(user));
        when(passwordService.matches("Password1!", user.getPasswordHash())).thenReturn(true);
        doNothing().when(userRepository).save(user);
        when(tokenService.issueToken(user)).thenReturn("test-token");

        LoginResult result = authService.login("123456789", "Password1!");

        assertNotNull(result);
        assertEquals(user, result.getUser());
        assertEquals("test-token", result.getToken());
        verify(userRepository).save(user);
        verify(tokenService).issueToken(user);
    }

    @Test
    void login_userNotFound_shouldThrow() {
        when(userRepository.findByStudentId("123456789")).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authService.login("123456789", "Password1!"));
        assertEquals(ErrorCode.AUTH_LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void login_passwordMismatch_shouldThrow() {
        User user = createUser(1L);
        when(userRepository.findByStudentId("123456789")).thenReturn(Optional.of(user));
        when(passwordService.matches("wrong", user.getPasswordHash())).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authService.login("123456789", "wrong"));
        assertEquals(ErrorCode.AUTH_LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void login_bannedUser_shouldThrow() {
        User user = createUser(1L);
        user.setStatus(UserStatus.BANNED);
        when(userRepository.findByStudentId("123456789")).thenReturn(Optional.of(user));
        when(passwordService.matches("Password1!", user.getPasswordHash())).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authService.login("123456789", "Password1!"));
        assertEquals(ErrorCode.USER_BANNED.getCode(), ex.getCode());
    }

    @Test
    void login_deactivatedUser_shouldThrow() {
        User user = createUser(1L);
        user.setStatus(UserStatus.DEACTIVATED);
        when(userRepository.findByStudentId("123456789")).thenReturn(Optional.of(user));
        when(passwordService.matches("Password1!", user.getPasswordHash())).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authService.login("123456789", "Password1!"));
        assertEquals(ErrorCode.USER_LOCKED.getCode(), ex.getCode());
    }

    @Test
    void login_blankStudentId_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            authService.login("", "Password1!"));
    }

    @Test
    void login_blankPassword_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
            authService.login("123456789", ""));
    }

    // === logout ===

    @Test
    void logout_success_shouldInvalidateToken() {
        authService.logout("token-to-invalidate");
        verify(tokenService).invalidateToken("token-to-invalidate");
    }

    @Test
    void logout_blankToken_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> authService.logout(""));
    }

    private User createUser(Long userId) {
        User user = new User();
        user.setUserId(userId);
        user.setStudentId("123456789");
        user.setNickname("TestUser");
        user.setPasswordHash("hashed_password");
        user.setCampus(Campus.XIANLIN);
        user.setStatus(UserStatus.NORMAL);
        return user;
    }
}
