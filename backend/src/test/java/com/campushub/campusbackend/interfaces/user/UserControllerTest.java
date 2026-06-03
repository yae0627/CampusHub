package com.campushub.campusbackend.interfaces.user;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserAvatarResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserProfileResponse;
import com.campushub.campusbackend.application.user.dto.response.UserProfileResponse;
import com.campushub.campusbackend.application.user.service.UserApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.service.TokenService;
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

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private UserApplicationService userApplicationService;
    @MockitoBean
    private AuthContextService authContextService;
    @MockitoBean
    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void getCurrentUserProfile_shouldReturn200() throws Exception {
        UserProfileResponse resp = new UserProfileResponse();
        resp.setUserId("1"); resp.setNickname("TestUser");
        resp.setCreditScore(BigDecimal.valueOf(80));
        when(userApplicationService.getCurrentUserProfile(1L)).thenReturn(resp);

        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.nickname").value("TestUser"));
    }

    @Test
    void getUserProfile_shouldReturn200() throws Exception {
        UserProfileResponse resp = new UserProfileResponse();
        resp.setUserId("10"); resp.setNickname("Target");
        when(userApplicationService.getUserProfile(eq(1L), eq(10L))).thenReturn(resp);

        mockMvc.perform(get("/api/users/10")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.userId").value("10"));
    }

    @Test
    void updateUserProfile_shouldReturn200() throws Exception {
        UpdateUserProfileResponse resp = new UpdateUserProfileResponse();
        resp.setNickname("Updated");
        when(userApplicationService.updateUserProfile(eq(1L), eq(1L), any())).thenReturn(resp);

        mockMvc.perform(put("/api/users/1/profile")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"Updated\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void updateUserAvatar_shouldReturn200() throws Exception {
        UpdateUserAvatarResponse resp = new UpdateUserAvatarResponse();
        resp.setAvatarUrl("https://img.com/avatar.png");
        when(userApplicationService.updateUserAvatar(eq(1L), eq(1L), any())).thenReturn(resp);

        mockMvc.perform(put("/api/users/1/avatar")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"imageId\":10}"))
            .andExpect(status().isOk());
    }

    @Test
    void updateUserPassword_shouldReturn200() throws Exception {
        doNothing().when(userApplicationService).updateUserPassword(eq(1L), eq(1L), any());

        mockMvc.perform(put("/api/users/1/password")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"OldPass1\",\"newPassword\":\"NewPass1\",\"confirmNewPassword\":\"NewPass1\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void deleteUserAccount_shouldReturn200() throws Exception {
        doNothing().when(userApplicationService).deleteUserAccount(1L, 1L);
        when(tokenService.resolveStudentId(anyString())).thenReturn("123456789");
        doNothing().when(tokenService).invalidateToken(anyString());

        mockMvc.perform(delete("/api/users/1")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(get("/api/users/me"))
            .andExpect(status().isUnauthorized());
    }
}
