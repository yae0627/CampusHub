package com.campushub.campusbackend.interfaces.credit;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.credit.dto.response.CreditRecordPageResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.service.CreditApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class CreditControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private CreditApplicationService creditApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void getCurrentUserCredit_shouldReturn200() throws Exception {
        CreditResponse resp = new CreditResponse(1L, BigDecimal.valueOf(85), "MEDIUM", 0, null);
        when(creditApplicationService.getCurrentUserCredit(1L)).thenReturn(resp);

        mockMvc.perform(get("/api/credits/me")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.level").value("MEDIUM"));
    }

    @Test
    void getUserCredit_shouldReturn200() throws Exception {
        CreditResponse resp = new CreditResponse(10L, BigDecimal.valueOf(90), "HIGH", 0, null);
        when(creditApplicationService.getUserCredit(10L)).thenReturn(resp);

        mockMvc.perform(get("/api/credits/10")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void listCreditRecords_shouldReturn200() throws Exception {
        when(creditApplicationService.listCreditRecords(eq(10L), any()))
            .thenReturn(new CreditRecordPageResponse(List.of(), 0L, 1, 10));

        mockMvc.perform(get("/api/credits/10/records")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(get("/api/credits/me"))
            .andExpect(status().isUnauthorized());
    }
}
