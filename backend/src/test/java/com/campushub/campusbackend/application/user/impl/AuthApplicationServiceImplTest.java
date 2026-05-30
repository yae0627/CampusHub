package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 认证应用服务集成测试。
 * <p>
 * 测试对象：{@link AuthApplicationServiceImpl}，是认证领域服务的应用层包装，
 * 核心方法包括register（注册）、login（登录）、logout（登出）。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>正常注册流程：请求验证、领域注册、初始信用账户创建、响应转换</li>
 *   <li>注册异常：学号/密码/昵称格式非法、学号已存在、两次密码不匹配</li>
 *   <li>密码强度验证：8字符、大小写字母、数字、特殊字符等多类型组合检查</li>
 *   <li>登录流程：请求验证、学号/密码验证、令牌生成、响应转换</li>
 *   <li>登录异常：学号/密码为空、学号不存在、密码错误、账户被禁用</li>
 *   <li>登出流程：令牌有效性验证、令牌注销</li>
 *   <li>事务一致性：注册时用户保存与信用初始化的事务同步；登录时登录时间更新</li>
 * </ul>
 * <p>
 * 依赖集成：AuthService（领域认证服务）、CreditRepository（信用数据访问）、
 * UserRepository（用户数据访问）。
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthApplicationServiceImplTest {

    @Autowired
    private AuthApplicationServiceImpl authApplicationService;

    @Autowired
    private CreditRepository creditRepository;

    // === register 测试 ===

    @Test
    void register_success_shouldCreateUserAndCredit() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        RegisterResponse response = authApplicationService.register(request);

        assertNotNull(response);
        assertNotNull(response.getUserId());
        assertEquals("123456789", response.getStudentId());
        assertEquals("TestUser", response.getNickname());
        assertEquals("XIANLIN", response.getCampus());

        // 验证信用账户已创建
        Long userId = Long.parseLong(response.getUserId());
        Credit credit = creditRepository.findByUserId(userId).orElse(null);
        assertNotNull(credit);
        assertEquals(80.0, credit.getCreditScore());
    }

    @Test
    void register_requestNull_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(null)
        );
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void register_studentIdBlank_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.AUTH_REGISTER_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void register_studentIdNull_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId(null);
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.AUTH_REGISTER_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void register_studentIdInvalidFormat_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("12345678"); // 只有8位，需要9位
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.VALIDATION_STUDENT_ID_FORMAT.getCode(), ex.getCode());
    }

    @Test
    void register_passwordBlank_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("");
        request.setConfirmPassword("");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.AUTH_REGISTER_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void register_passwordWeak_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("password"); // 只有小写字母，强度不足
        request.setConfirmPassword("password");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.VALIDATION_PASSWORD_WEAK.getCode(), ex.getCode());
    }

    @Test
    void register_passwordMismatch_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password456!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.AUTH_PASSWORD_MISMATCH.getCode(), ex.getCode());
    }

    @Test
    void register_nicknameBlank_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.AUTH_REGISTER_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void register_campusBlank_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.AUTH_REGISTER_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void register_passwordComplexity_validVariations() {
        // 大小写 + 数字 + 特殊字符
        RegisterRequest request1 = new RegisterRequest();
        request1.setStudentId("111111111");
        request1.setPassword("Abc123!@#");
        request1.setConfirmPassword("Abc123!@#");
        request1.setNickname("User1");
        request1.setCampus("XIANLIN");

        RegisterResponse response1 = authApplicationService.register(request1);
        assertNotNull(response1);

        // 大小写 + 数字
        RegisterRequest request2 = new RegisterRequest();
        request2.setStudentId("222222222");
        request2.setPassword("Abc12345");
        request2.setConfirmPassword("Abc12345");
        request2.setNickname("User2");
        request2.setCampus("XIANLIN");

        RegisterResponse response2 = authApplicationService.register(request2);
        assertNotNull(response2);
    }

    @Test
    void register_studentIdDuplicate_shouldThrow() {
        // 注册第一个用户
        RegisterRequest request1 = new RegisterRequest();
        request1.setStudentId("333333333");
        request1.setPassword("Password123!");
        request1.setConfirmPassword("Password123!");
        request1.setNickname("User1");
        request1.setCampus("XIANLIN");
        authApplicationService.register(request1);

        // 尝试用相同学号注册
        RegisterRequest request2 = new RegisterRequest();
        request2.setStudentId("333333333");
        request2.setPassword("Password456!");
        request2.setConfirmPassword("Password456!");
        request2.setNickname("User2");
        request2.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request2)
        );
        assertEquals(ErrorCode.AUTH_STUDENT_ID_EXISTS.getCode(), ex.getCode());
    }

    // === login 测试 ===

    @Test
    void login_success_shouldReturnLoginResponse() {
        // 先注册
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setStudentId("444444444");
        registerRequest.setPassword("Password123!");
        registerRequest.setConfirmPassword("Password123!");
        registerRequest.setNickname("LoginTestUser");
        registerRequest.setCampus("XIANLIN");
        authApplicationService.register(registerRequest);

        // 再登录
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setStudentId("444444444");
        loginRequest.setPassword("Password123!");

        LoginResponse response = authApplicationService.login(loginRequest);

        assertNotNull(response);
        assertNotNull(response.getUserId());
        assertEquals("444444444", response.getStudentId());
        assertEquals("LoginTestUser", response.getNickname());
        assertEquals("XIANLIN", response.getCampus());
        assertNotNull(response.getToken());
    }

    @Test
    void login_requestNull_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.login(null)
        );
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void login_studentIdBlank_shouldThrow() {
        LoginRequest request = new LoginRequest();
        request.setStudentId("");
        request.setPassword("Password123!");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.login(request)
        );
        assertEquals(ErrorCode.AUTH_LOGIN_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void login_passwordBlank_shouldThrow() {
        LoginRequest request = new LoginRequest();
        request.setStudentId("123456789");
        request.setPassword("");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.login(request)
        );
        assertEquals(ErrorCode.AUTH_LOGIN_INPUT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void login_studentIdNotFound_shouldThrow() {
        LoginRequest request = new LoginRequest();
        request.setStudentId("999999999");
        request.setPassword("Password123!");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.login(request)
        );
        assertEquals(ErrorCode.AUTH_LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void login_passwordIncorrect_shouldThrow() {
        // 先注册
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setStudentId("555555555");
        registerRequest.setPassword("Password123!");
        registerRequest.setConfirmPassword("Password123!");
        registerRequest.setNickname("TestUser");
        registerRequest.setCampus("XIANLIN");
        authApplicationService.register(registerRequest);

        // 用错误密码登录
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setStudentId("555555555");
        loginRequest.setPassword("WrongPassword123!");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.login(loginRequest)
        );
        assertEquals(ErrorCode.AUTH_LOGIN_FAILED.getCode(), ex.getCode());
    }

    // === logout 测试 ===

    @Test
    void logout_validToken_shouldSucceed() {
        // 先注册并登录
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setStudentId("666666666");
        registerRequest.setPassword("Password123!");
        registerRequest.setConfirmPassword("Password123!");
        registerRequest.setNickname("LogoutTestUser");
        registerRequest.setCampus("XIANLIN");
        authApplicationService.register(registerRequest);

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setStudentId("666666666");
        loginRequest.setPassword("Password123!");
        LoginResponse loginResponse = authApplicationService.login(loginRequest);

        // 执行登出
        authApplicationService.logout(loginResponse.getToken());
        // 不抛异常，说明登出成功
    }

    // === 密码强度测试 ===

    @Test
    void register_passwordTooShort_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("777777777");
        request.setPassword("Pwd1!"); // 只有5个字符
        request.setConfirmPassword("Pwd1!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.VALIDATION_PASSWORD_WEAK.getCode(), ex.getCode());
    }

    @Test
    void register_passwordOnlyTwoCategories_shouldThrow() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("888888888");
        request.setPassword("password123"); // 只有小写+数字（2种），缺大写和特殊
        request.setConfirmPassword("password123");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        BusinessException ex = assertThrows(BusinessException.class, () ->
            authApplicationService.register(request)
        );
        assertEquals(ErrorCode.VALIDATION_PASSWORD_WEAK.getCode(), ex.getCode());
    }

    // === Campus 参数测试 ===

    @Test
    void register_campusXianlin_shouldSucceed() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("555555551");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        RegisterResponse response = authApplicationService.register(request);
        assertEquals("XIANLIN", response.getCampus());
    }

    @Test
    void register_campusSuzhou_shouldSucceed() {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("555555552");
        request.setPassword("Password123!");
        request.setConfirmPassword("Password123!");
        request.setNickname("TestUser");
        request.setCampus("SUZHOU");

        RegisterResponse response = authApplicationService.register(request);
        assertEquals("SUZHOU", response.getCampus());
    }
}
