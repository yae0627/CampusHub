package com.campushub.campusbackend.interfaces.order;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.order.dto.response.*;
import com.campushub.campusbackend.application.order.service.OrderApplicationService;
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
class OrderControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private OrderApplicationService orderApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void listMyOrders_shouldReturn200() throws Exception {
        OrderPageResponse page = new OrderPageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(orderApplicationService.listMyOrders(eq(1L), any(), any(), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/api/orders/me")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void getOrderDetail_shouldReturn200() throws Exception {
        OrderDetailResponse resp = new OrderDetailResponse();
        resp.setOrderId(100L);
        when(orderApplicationService.getOrderDetail(1L, 100L)).thenReturn(resp);

        mockMvc.perform(get("/api/orders/100")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void createOrder_shouldReturn200() throws Exception {
        CreateOrderResponse resp = new CreateOrderResponse();
        resp.setOrderId(1L); resp.setDemandId(100L);
        when(orderApplicationService.createOrder(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/orders")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"demandId\":100}"))
            .andExpect(status().isOk());
    }

    @Test
    void completeOrder_shouldReturn200() throws Exception {
        doNothing().when(orderApplicationService).completeOrder(1L, 100L);

        mockMvc.perform(put("/api/orders/100/complete")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void cancelOrder_shouldReturn200() throws Exception {
        doNothing().when(orderApplicationService).cancelOrder(1L, 100L);

        mockMvc.perform(put("/api/orders/100/cancel")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void applyOrder_shouldReturn200() throws Exception {
        when(orderApplicationService.applyOrder(eq(1L), any())).thenReturn(new ApplyOrderResponse());

        mockMvc.perform(post("/api/order-requests")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"demandId\":100}"))
            .andExpect(status().isOk());
    }

    @Test
    void approveOrderRequest_shouldReturn200() throws Exception {
        doNothing().when(orderApplicationService).approveOrderRequest(1L, 10L);

        mockMvc.perform(post("/api/order-requests/10/approve")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void rejectOrderRequest_shouldReturn200() throws Exception {
        doNothing().when(orderApplicationService).rejectOrderRequest(1L, 10L);

        mockMvc.perform(post("/api/order-requests/10/reject")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void cancelOrderRequest_shouldReturn200() throws Exception {
        doNothing().when(orderApplicationService).cancelOrderRequest(1L, 10L);

        mockMvc.perform(post("/api/order-requests/10/cancel")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void listOrderRequestsByDemand_shouldReturn200() throws Exception {
        when(orderApplicationService.listOrderRequestsByDemand(1L, 100L)).thenReturn(List.of());

        mockMvc.perform(get("/api/demands/100/order-requests")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(get("/api/orders/me"))
            .andExpect(status().isUnauthorized());
    }
}
