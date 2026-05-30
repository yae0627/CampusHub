package com.campushub.campusbackend.interfaces.report;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.report.dto.response.*;
import com.campushub.campusbackend.application.report.service.ReportApplicationService;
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
class ReportControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private ReportApplicationService reportApplicationService;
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
    void createReport_shouldReturn200() throws Exception {
        CreateReportResponse resp = new CreateReportResponse();
        resp.setReportId(1L); resp.setStatus("PENDING");
        when(reportApplicationService.createReport(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/reports")
                .header("Authorization", "Bearer user-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"USER\",\"targetId\":20,\"reason\":\"Report reason\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void listReports_admin_shouldReturn200() throws Exception {
        ReportPageResponse page = new ReportPageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(reportApplicationService.listReports(any(), anyInt(), anyInt(), eq(2L))).thenReturn(page);

        mockMvc.perform(get("/api/admin/reports")
                .header("Authorization", "Bearer admin-token"))
            .andExpect(status().isOk());
    }

    @Test
    void getReportDetail_admin_shouldReturn200() throws Exception {
        ReportDetailResponse resp = new ReportDetailResponse();
        resp.setReportId(1L);
        when(reportApplicationService.getReportDetail(1L, 2L)).thenReturn(resp);

        mockMvc.perform(get("/api/admin/reports/1")
                .header("Authorization", "Bearer admin-token"))
            .andExpect(status().isOk());
    }

    @Test
    void adjudicateReport_admin_shouldReturn200() throws Exception {
        AdjudicateReportResponse resp = new AdjudicateReportResponse();
        resp.setReportId(1L); resp.setStatus("APPROVED");
        when(reportApplicationService.adjudicateReport(eq(1L), any(), eq(2L))).thenReturn(resp);

        mockMvc.perform(post("/api/admin/reports/1/adjudicate")
                .header("Authorization", "Bearer admin-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"EXECUTE\",\"reason\":\"Valid\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void createReport_noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(post("/api/reports").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }
}
