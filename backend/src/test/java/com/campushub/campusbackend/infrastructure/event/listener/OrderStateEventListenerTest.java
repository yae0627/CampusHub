package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.dispute.event.DisputeCreatedEvent;
import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.review.event.ReviewCreatedEvent;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderStateEventListenerTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DomainEventPublisher domainEventPublisher;

    @InjectMocks
    private OrderStateEventListener listener;

    @Test
    void onReviewCreated_single_shouldConfirmReview() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        doAnswer(inv -> null).when(orderRepository).save(any(Order.class));

        listener.onReviewCreated(new ReviewCreatedEvent(1L, 1L, 10L, 20L, BigDecimal.valueOf(5), "Great", java.time.LocalDateTime.now()));

        assertEquals(1, order.getPendingReviewFlag());
    }

    @Test
    void onReviewCreated_both_shouldPublishCompleted() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        order.confirmComplete(10L);
        order.confirmComplete(20L); // PENDING_REVIEW
        order.confirmReview(20L); // provider already reviewed

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        doAnswer(inv -> null).when(orderRepository).save(any(Order.class));
        doNothing().when(domainEventPublisher).publish(any());

        when(userRepository.findById(10L)).thenReturn(Optional.empty());
        when(userRepository.findById(20L)).thenReturn(Optional.empty());

        listener.onReviewCreated(new ReviewCreatedEvent(1L, 1L, 10L, 20L, BigDecimal.valueOf(5), "Great", java.time.LocalDateTime.now()));

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        verify(domainEventPublisher).publish(any());
    }

    @Test
    void onReviewCreated_orderNotFound_shouldNotThrow() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
            listener.onReviewCreated(new ReviewCreatedEvent(1L, 1L, 10L, 20L, BigDecimal.valueOf(5), "Great", java.time.LocalDateTime.now())));
    }

    @Test
    void onDisputeCreated_shouldMarkDisputed() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        doAnswer(inv -> null).when(orderRepository).save(any(Order.class));

        listener.onDisputeCreated(new DisputeCreatedEvent(1L, 100L, 10L, 20L));

        assertEquals(OrderStatus.IN_DISPUTE, order.getStatus());
    }

    @Test
    void onDisputeCreated_orderNotFound_shouldNotThrow() {
        when(orderRepository.findById(100L)).thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
            listener.onDisputeCreated(new DisputeCreatedEvent(1L, 100L, 10L, 20L)));
    }
}
