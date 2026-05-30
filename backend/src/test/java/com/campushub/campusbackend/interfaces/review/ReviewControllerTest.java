package com.campushub.campusbackend.interfaces.review;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.review.dto.response.CreateReviewResponse;
import com.campushub.campusbackend.application.review.service.ReviewApplicationService;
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
class ReviewControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewApplicationService reviewApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void createReview_shouldReturn200() throws Exception {
        CreateReviewResponse resp = new CreateReviewResponse();
        resp.setReviewId(1L);
        when(reviewApplicationService.createReview(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/reviews")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":100,\"score\":4.0,\"content\":\"Good\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void getOrderReviews_shouldReturn200() throws Exception {
        when(reviewApplicationService.getOrderReviews(1L, 100L)).thenReturn(List.of());

        mockMvc.perform(get("/api/orders/100/reviews")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void updateReview_shouldReturn200() throws Exception {
        doNothing().when(reviewApplicationService).updateReview(eq(1L), eq(1L), any());

        mockMvc.perform(put("/api/reviews/1")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":5.0,\"content\":\"Updated\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void deleteReview_shouldReturn200() throws Exception {
        doNothing().when(reviewApplicationService).deleteReview(1L, 1L);

        mockMvc.perform(delete("/api/reviews/1")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(post("/api/reviews").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }
}
