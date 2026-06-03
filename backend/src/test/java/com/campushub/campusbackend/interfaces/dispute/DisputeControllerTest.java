package com.campushub.campusbackend.interfaces.dispute;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.dispute.dto.response.*;
import com.campushub.campusbackend.application.dispute.service.DisputeApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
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
class DisputeControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private DisputeApplicationService disputeApplicationService;
    @MockitoBean
    private AuthContextService authContextService;
    private AuthContext userContext;
    private AuthContext adminContext;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        userContext = new AuthContext(1L, "123456789", Identity.NORMAL);
        adminContext = new AuthContext(2L, "000000001", Identity.ADMIN);
        when(authContextService.resolve("Bearer user-token")).thenReturn(userContext);
        when(authContextService.resolve("Bearer admin-token")).thenReturn(adminContext);
    }

    @Test
    void createDispute_shouldReturn200() throws Exception {
        CreateDisputeResponse resp = new CreateDisputeResponse();
        resp.setDisputeId(1L);
        when(disputeApplicationService.createDispute(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/disputes")
                .header("Authorization", "Bearer user-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":100,\"reason\":\"Issue\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void getDisputeDetail_shouldReturn200() throws Exception {
        DisputeDetailResponse resp = new DisputeDetailResponse();
        resp.setDisputeId(1L);
        when(disputeApplicationService.getDisputeDetail(1L, 1L)).thenReturn(resp);

        mockMvc.perform(get("/api/disputes/1")
                .header("Authorization", "Bearer user-token"))
            .andExpect(status().isOk());
    }

    @Test
    void listDisputes_shouldReturn200() throws Exception {
        DisputePageResponse page = new DisputePageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(disputeApplicationService.listDisputes(eq(1L), eq("my"), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/api/disputes?scope=my")
                .header("Authorization", "Bearer user-token"))
            .andExpect(status().isOk());
    }

    @Test
    void voteDispute_shouldReturn200() throws Exception {
        VoteDisputeResponse resp = new VoteDisputeResponse();
        resp.setDisputeId(1L); resp.setSupportCount(1);
        when(disputeApplicationService.voteDispute(eq(1L), eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/disputes/1/votes")
                .header("Authorization", "Bearer user-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"SUPPORT\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void revokeVote_shouldReturn200() throws Exception {
        VoteDisputeResponse resp = new VoteDisputeResponse();
        resp.setDisputeId(1L);
        when(disputeApplicationService.revokeVote(1L, 1L)).thenReturn(resp);

        mockMvc.perform(delete("/api/disputes/1/votes")
                .header("Authorization", "Bearer user-token"))
            .andExpect(status().isOk());
    }

    @Test
    void adjudicateDispute_admin_shouldReturn200() throws Exception {
        AdjudicateDisputeResponse resp = new AdjudicateDisputeResponse();
        resp.setDisputeId(1L);
        when(disputeApplicationService.adjudicateDispute(eq(1L), any(), eq(2L))).thenReturn(resp);

        mockMvc.perform(post("/api/admin/disputes/1/adjudicate")
                .header("Authorization", "Bearer admin-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"EXECUTE\",\"reason\":\"Valid\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(post("/api/disputes").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }
}
