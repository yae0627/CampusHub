package com.campushub.campusbackend.interfaces.user;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.user.dto.response.AdminUserDetailResponse;
import com.campushub.campusbackend.application.user.dto.response.AdminUserPageResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserStatusResponse;
import com.campushub.campusbackend.application.user.service.UserAdminApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class UserAdminControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private UserAdminApplicationService userAdminApplicationService;
    @MockitoBean
    private AuthContextService authContextService;
    private AuthContext adminContext;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        adminContext = new AuthContext(1L, "000000001", Identity.ADMIN);
        when(authContextService.resolve("Bearer admin-token")).thenReturn(adminContext);
    }

    @Test
    void listUsers_admin_shouldReturn200() throws Exception {
        AdminUserPageResponse page = new AdminUserPageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(userAdminApplicationService.listUsers(any(), eq(1L))).thenReturn(page);

        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer admin-token"))
            .andExpect(status().isOk());
    }

    @Test
    void getUserDetail_admin_shouldReturn200() throws Exception {
        AdminUserDetailResponse resp = new AdminUserDetailResponse();
        resp.setUserId("10"); resp.setNickname("Target");
        when(userAdminApplicationService.getUserDetail(10L, 1L)).thenReturn(resp);

        mockMvc.perform(get("/api/admin/users/10")
                .header("Authorization", "Bearer admin-token"))
            .andExpect(status().isOk());
    }

    @Test
    void updateUserStatus_admin_shouldReturn200() throws Exception {
        UpdateUserStatusResponse resp = new UpdateUserStatusResponse();
        resp.setUserId("10"); resp.setStatus(UserStatus.BANNED);
        when(userAdminApplicationService.updateUserStatus(eq(10L), any(), eq(1L))).thenReturn(resp);

        mockMvc.perform(patch("/api/admin/users/10/status")
                .header("Authorization", "Bearer admin-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"BANNED\",\"reason\":\"Violation\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void listUsers_nonAdmin_shouldReturn401() throws Exception {
        AuthContext normalCtx = new AuthContext(10L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer user-token")).thenReturn(normalCtx);
        when(userAdminApplicationService.listUsers(any(), eq(10L)))
            .thenThrow(new BusinessException(ErrorCode.USER_ACCESS_DENIED));

        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer user-token"))
            .andExpect(status().isBadRequest());
    }
}
