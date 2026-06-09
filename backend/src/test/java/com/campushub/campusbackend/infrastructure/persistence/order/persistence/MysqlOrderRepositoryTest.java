package com.campushub.campusbackend.infrastructure.persistence.order.persistence;

import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(MysqlOrderRepository.class)
class MysqlOrderRepositoryTest {

    @Autowired
    private OrderRepository orderRepository;

    private Order savedOrder;

    @BeforeEach
    void setUp() {
        Order order = Order.createOrder(100L, 10L, BigDecimal.valueOf(50));
        order.acceptOrder(20L);
        orderRepository.save(order);
        savedOrder = order;
    }

    @Test
    void save_shouldPersistAndAssignId() {
        assertNotNull(savedOrder.getOrderId());
        assertEquals(100L, savedOrder.getDemandId());
        assertEquals(OrderStatus.IN_PROGRESS, savedOrder.getStatus());
    }

    @Test
    void findById_existing_shouldReturnOrder() {
        Optional<Order> result = orderRepository.findById(savedOrder.getOrderId());

        assertTrue(result.isPresent());
        assertEquals(100L, result.get().getDemandId());
    }

    @Test
    void findById_notExisting_shouldReturnEmpty() {
        assertTrue(orderRepository.findById(99999L).isEmpty());
    }

    @Test
    void findByDemandId_shouldReturnOrder() {
        Optional<Order> result = orderRepository.findByDemandId(100L);

        assertTrue(result.isPresent());
        assertEquals(savedOrder.getOrderId(), result.get().getOrderId());
    }

    @Test
    void existsByDemandId_shouldReturnTrue() {
        assertTrue(orderRepository.existsByDemandId(100L));
    }

    @Test
    void existsById_shouldReturnTrue() {
        assertTrue(orderRepository.existsById(savedOrder.getOrderId()));
    }

    @Test
    void findByUserId_asPublisher_shouldReturnOrders() {
        List<Order> orders = orderRepository.findByUserId(10L, true, null, 1, 10);

        assertFalse(orders.isEmpty());
        assertEquals(10L, orders.get(0).getClientId());
    }

    @Test
    void findByUserId_asProvider_shouldReturnOrders() {
        List<Order> orders = orderRepository.findByUserId(20L, false, null, 1, 10);

        assertFalse(orders.isEmpty());
        assertEquals(20L, orders.get(0).getProviderId());
    }

    @Test
    void findByUserId_allRoles_shouldReturnOrders() {
        List<Order> orders = orderRepository.findByUserId(10L, null, null, 1, 10);

        assertFalse(orders.isEmpty());
    }

    @Test
    void findByUserId_byStatus_shouldFilter() {
        Order another = Order.createOrder(101L, 10L, BigDecimal.ONE);
        another.acceptOrder(20L);
        orderRepository.save(another);

        List<Order> inProgress = orderRepository.findByUserId(10L, null, "IN_PROGRESS", 1, 10);
        assertFalse(inProgress.isEmpty());
    }

    @Test
    void countByUserId_shouldReturnCount() {
        long count = orderRepository.countByUserId(10L, true, null);
        assertEquals(1, count);
    }

    @Test
    void deleteById_shouldRemoveOrder() {
        orderRepository.deleteById(savedOrder.getOrderId());

        assertFalse(orderRepository.existsById(savedOrder.getOrderId()));
    }
}
