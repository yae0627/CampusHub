package com.campushub.campusbackend.interfaces.user;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.service.AuthApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private AuthApplicationService authApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void register_success_shouldReturn200() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setStudentId("123456789");
        request.setPassword("Abc123!@");
        request.setConfirmPassword("Abc123!@");
        request.setNickname("TestUser");
        request.setCampus("XIANLIN");

        RegisterResponse response = new RegisterResponse();
        response.setUserId("1");
        response.setStudentId("123456789");
        response.setNickname("TestUser");
        response.setCampus("XIANLIN");
        when(authApplicationService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(2000))
            .andExpect(jsonPath("$.data.userId").value("1"));
    }

    @Test
    void register_validationError_shouldReturn400() throws Exception {
        when(authApplicationService.register(any()))
            .thenThrow(new BusinessException(ErrorCode.AUTH_REGISTER_INPUT_BLANK, "学号不能为空"));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void login_success_shouldReturn200() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setStudentId("123456789");
        request.setPassword("Password1!");

        LoginResponse response = new LoginResponse();
        response.setUserId("1");
        response.setStudentId("123456789");
        response.setNickname("TestUser");
        response.setToken("test-token");
        when(authApplicationService.login(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.token").value("test-token"));
    }

    @Test
    void logout_success_shouldReturn200() throws Exception {
        when(authContextService.extractToken("Bearer test-token")).thenReturn("test-token");

        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void logout_noToken_shouldReturn401() throws Exception {
        when(authContextService.extractToken(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "认证令牌缺失"));

        mockMvc.perform(post("/api/auth/logout"))
            .andExpect(status().isUnauthorized());
    }
}
