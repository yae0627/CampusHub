package com.campushub.campusbackend.infrastructure.persistence.order.persistence;

import com.campushub.campusbackend.domain.order.enums.OrderStatus;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.infrastructure.persistence.order.jpa.OrderJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.order.jpa.SpringDataOrderJpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的订单仓储实现。
 */
@Repository
@Primary
public class MysqlOrderRepository implements OrderRepository {
    private final SpringDataOrderJpaRepository jpaRepository;

    public MysqlOrderRepository(SpringDataOrderJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Order> findById(Long orderId) {
        return jpaRepository.findById(orderId).map(this::toDomain);
    }

    @Override
    public Optional<Order> findByDemandId(Long demandId) {
        return jpaRepository.findByDemandId(demandId).map(this::toDomain);
    }

    @Override
    public List<Order> findByUserId(Long userId, Boolean asPublisher, String status, int page, int pageSize) {
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 10 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize, Sort.by(Sort.Direction.DESC, "createdDate"));

        OrderStatus statusEnum = parseStatus(status);
        Page<OrderJpaEntity> result;

        if (asPublisher == null) {
            result = jpaRepository.findByUserId(userId, statusEnum, pageable);
        } else if (asPublisher) {
            result = jpaRepository.findByClientId(userId, statusEnum, pageable);
        } else {
            result = jpaRepository.findByProviderId(userId, statusEnum, pageable);
        }

        return result.stream().map(this::toDomain).toList();
    }

    @Override
    public long countByUserId(Long userId, Boolean asPublisher, String status) {
        OrderStatus statusEnum = parseStatus(status);

        if (asPublisher == null) {
            return jpaRepository.countByUserId(userId, statusEnum);
        } else if (asPublisher) {
            return jpaRepository.countByClientId(userId, statusEnum);
        } else {
            return jpaRepository.countByProviderId(userId, statusEnum);
        }
    }

    @Override
    public void save(Order order) {
        OrderJpaEntity saved = jpaRepository.save(toEntity(order));
        order.setOrderId(saved.getOrderId());
    }

    @Override
    public void deleteById(Long orderId) {
        jpaRepository.deleteById(orderId);
    }

    @Override
    public boolean existsById(Long orderId) {
        return jpaRepository.existsById(orderId);
    }

    @Override
    public boolean existsByDemandId(Long demandId) {
        return jpaRepository.existsByDemandId(demandId);
    }

    @Override
    public List<Order> findExpiredPendingReviews() {
        java.time.LocalDateTime deadline = java.time.LocalDateTime.now().minusHours(48);
        List<OrderJpaEntity> entities = jpaRepository.findExpiredPendingReviews(deadline);
        return entities.stream()
            .map(this::toDomain)
            .filter(order -> order.getPendingReviewFlag() != 3) // 排除双方都已评价的
            .toList();
    }

    @Override
    public List<Order> findPendingReviewByUserId(Long userId) {
        List<OrderJpaEntity> entities = jpaRepository.findPendingReviewByUserId(userId);
        return entities.stream()
            .map(this::toDomain)
            .filter(order -> {
                if (order.getClientId().equals(userId)) {
                    return (order.getPendingReviewFlag() & 1) == 0;
                }
                if (order.getProviderId().equals(userId)) {
                    return (order.getPendingReviewFlag() & 2) == 0;
                }
                return false;
            })
            .toList();
    }

    private Order toDomain(OrderJpaEntity entity) {
        Order order = new Order();
        order.setOrderId(entity.getOrderId());
        order.setDemandId(entity.getDemandId());
        order.setClientId(entity.getClientId());
        order.setProviderId(entity.getProviderId());
        order.setReward(entity.getReward());
        order.setStatus(entity.getStatus());
        order.setCompleteFlag(entity.getCompleteFlag());
        order.setCancelFlag(entity.getCancelFlag());
        order.setPendingReviewFlag(entity.getPendingReviewFlag());
        order.setCreatedDate(defaultDate(entity.getCreatedDate()));
        order.setAcceptedDate(entity.getAcceptedDate());
        order.setCompletedDate(entity.getCompletedDate());
        order.setPendingReviewDate(entity.getPendingReviewDate());
        order.setCanceledDate(entity.getCanceledDate());
        order.setVersion(entity.getVersion());
        return order;
    }

    private OrderJpaEntity toEntity(Order order) {
        OrderJpaEntity entity = new OrderJpaEntity();
        entity.setOrderId(order.getOrderId());
        entity.setDemandId(order.getDemandId());
        entity.setClientId(order.getClientId());
        entity.setProviderId(order.getProviderId());
        entity.setReward(order.getReward());
        entity.setStatus(order.getStatus());
        entity.setCompleteFlag(order.getCompleteFlag());
        entity.setCancelFlag(order.getCancelFlag());
        entity.setPendingReviewFlag(order.getPendingReviewFlag());
        entity.setCreatedDate(defaultDate(order.getCreatedDate()));
        entity.setAcceptedDate(order.getAcceptedDate());
        entity.setCompletedDate(order.getCompletedDate());
        entity.setPendingReviewDate(order.getPendingReviewDate());
        entity.setCanceledDate(order.getCanceledDate());
        entity.setVersion(order.getVersion());
        return entity;
    }

    private OrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return OrderStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }

    @Override
    public int countActiveByPartyId(Long userId) {
        return (int) jpaRepository.countActiveByPartyId(userId);
    }

    @Override
    public List<Order> findAllByIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return jpaRepository.findAllById(orderIds).stream()
            .map(this::toDomain)
            .toList();
    }
}
