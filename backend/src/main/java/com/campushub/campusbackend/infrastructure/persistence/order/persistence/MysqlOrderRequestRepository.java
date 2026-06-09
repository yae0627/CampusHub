package com.campushub.campusbackend.infrastructure.persistence.order.persistence;

import com.campushub.campusbackend.domain.order.model.OrderRequest;
import com.campushub.campusbackend.domain.order.repository.OrderRequestRepository;
import com.campushub.campusbackend.infrastructure.persistence.order.jpa.OrderRequestJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.order.jpa.SpringDataOrderRequestJpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的接单请求仓储实现。
 */
@Repository
@Primary
public class MysqlOrderRequestRepository implements OrderRequestRepository {
    private final SpringDataOrderRequestJpaRepository jpaRepository;

    public MysqlOrderRequestRepository(SpringDataOrderRequestJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<OrderRequest> findById(Long requestId) {
        return jpaRepository.findById(requestId).map(this::toDomain);
    }

    @Override
    public List<OrderRequest> findByDemandId(Long demandId) {
        return jpaRepository.findByDemandIdOrderByCreatedDateAsc(demandId)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public Optional<OrderRequest> findByDemandIdAndProviderId(Long demandId, Long providerId) {
        return jpaRepository.findByDemandIdAndProviderId(demandId, providerId).map(this::toDomain);
    }

    @Override
    public void save(OrderRequest orderRequest) {
        OrderRequestJpaEntity saved = jpaRepository.save(toEntity(orderRequest));
        orderRequest.setRequestId(saved.getRequestId());
    }

    @Override
    public void deleteById(Long requestId) {
        jpaRepository.deleteById(requestId);
    }

    @Override
    public boolean existsByDemandIdAndProviderId(Long demandId, Long providerId) {
        return jpaRepository.existsByDemandIdAndProviderId(demandId, providerId);
    }

    private OrderRequest toDomain(OrderRequestJpaEntity entity) {
        OrderRequest request = new OrderRequest();
        request.setRequestId(entity.getRequestId());
        request.setDemandId(entity.getDemandId());
        request.setClientId(entity.getClientId());
        request.setProviderId(entity.getProviderId());
        request.setRequestMessage(entity.getRequestMessage());
        request.setStatus(entity.getStatus());
        request.setCreatedDate(defaultDate(entity.getCreatedDate()));
        request.setActedDate(entity.getActedDate());
        request.setVersion(entity.getVersion());
        return request;
    }

    private OrderRequestJpaEntity toEntity(OrderRequest request) {
        OrderRequestJpaEntity entity = new OrderRequestJpaEntity();
        entity.setRequestId(request.getRequestId());
        entity.setDemandId(request.getDemandId());
        entity.setClientId(request.getClientId());
        entity.setProviderId(request.getProviderId());
        entity.setRequestMessage(request.getRequestMessage());
        entity.setStatus(request.getStatus());
        entity.setCreatedDate(defaultDate(request.getCreatedDate()));
        entity.setActedDate(request.getActedDate());
        entity.setVersion(request.getVersion());
        return entity;
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }

    @Override
    public int updateRequestStatusWithVersion(Long requestId,
                                              com.campushub.campusbackend.domain.order.enums.OrderRequestStatus expectedStatus,
                                              com.campushub.campusbackend.domain.order.enums.OrderRequestStatus newStatus,
                                              Long expectedVersion) {
        return jpaRepository.updateRequestStatusWithVersion(requestId, expectedStatus, newStatus, expectedVersion);
    }
}
