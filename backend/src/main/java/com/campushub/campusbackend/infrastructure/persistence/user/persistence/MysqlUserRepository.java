package com.campushub.campusbackend.infrastructure.persistence.user.persistence;

import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.persistence.user.jpa.SpringDataUserJpaRepository;
import com.campushub.campusbackend.infrastructure.persistence.user.jpa.UserJpaEntity;

import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的用户仓储实现。
 */
@Repository
@Primary
public class MysqlUserRepository implements UserRepository {
    private final SpringDataUserJpaRepository jpaRepository;

    public MysqlUserRepository(SpringDataUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<User> findByStudentId(String studentId) {
        return jpaRepository.findByStudentId(studentId).map(this::toDomain);
    }

    @Override
    public Optional<User> findById(Long userId) {
        return jpaRepository.findById(userId).map(this::toDomain);
    }

    @Override
    public List<User> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsByStudentId(String studentId) {
        return jpaRepository.existsByStudentId(studentId);
    }

    @Override
    public List<User> findAllByIds(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        return jpaRepository.findAllById(userIds).stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public void save(User user) {
        UserJpaEntity saved = jpaRepository.save(toEntity(user));
        user.setUserId(saved.getUserId());
    }

    @Override
    public List<User> findUsers(String keyword, UserStatus status, int page, int pageSize) {
        Specification<UserJpaEntity> spec = buildUserSpecification(keyword, status);
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 20 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize, Sort.by(Sort.Direction.DESC, "registrationDate"));
        return jpaRepository.findAll(spec, pageable).stream().map(this::toDomain).toList();
    }

    @Override
    public long countUsers(String keyword, UserStatus status) {
        Specification<UserJpaEntity> spec = buildUserSpecification(keyword, status);
        return jpaRepository.count(spec);
    }

    /**
     * 构建用户列表查询的 JPA 动态条件规格。
     * 支持按学号、昵称、邮箱模糊搜索，以及按用户状态精确过滤。
     *
     * @param keyword 搜索关键词
     * @param status  用户状态过滤
     * @return JPA 规格对象
     */
    private Specification<UserJpaEntity> buildUserSpecification(String keyword, UserStatus status) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                jakarta.persistence.criteria.Predicate studentIdLike =
                    cb.like(cb.lower(root.get("studentId")), pattern);
                jakarta.persistence.criteria.Predicate nicknameLike =
                    cb.like(cb.lower(root.get("nickname")), pattern);
                jakarta.persistence.criteria.Predicate emailLike =
                    cb.like(cb.lower(root.get("email")), pattern);
                predicates.add(cb.or(studentIdLike, nicknameLike, emailLike));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * 将 JPA 实体转换为用户领域模型。
     *
     * @param entity 用户 JPA 实体
     * @return 用户领域模型
     */
    private User toDomain(UserJpaEntity entity) {
        User user = new User();
        user.setUserId(entity.getUserId());
        user.setStudentId(entity.getStudentId());
        user.setPasswordHash(entity.getPasswordHash());
        user.setNickname(entity.getNickname());
        user.setCampus(entity.getCampus());
        user.setEmail(entity.getEmail());
        user.setAvatarUrl(entity.getAvatarUrl());
        user.setRegistrationDate(entity.getRegistrationDate());
        user.setLastLoginDate(entity.getLastLoginDate());
        user.setUpdatedDate(entity.getUpdatedDate());
        user.setIdentity(entity.getIdentity());
        user.setStatus(entity.getStatus());
        user.setPendingStatus(entity.getPendingStatus());
        return user;
    }

    /**
     * 将用户领域模型转换为 JPA 实体。
     *
     * @param user 用户领域模型
     * @return 用户 JPA 实体
     */
    private UserJpaEntity toEntity(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.setUserId(user.getUserId());
        entity.setStudentId(user.getStudentId());
        entity.setPasswordHash(user.getPasswordHash());
        entity.setNickname(user.getNickname());
        entity.setCampus(user.getCampus());
        entity.setEmail(user.getEmail());
        entity.setAvatarUrl(user.getAvatarUrl());
        entity.setRegistrationDate(user.getRegistrationDate());
        entity.setLastLoginDate(user.getLastLoginDate());
        entity.setUpdatedDate(user.getUpdatedDate());
        entity.setIdentity(user.getIdentity());
        entity.setStatus(user.getStatus());
        entity.setPendingStatus(user.getPendingStatus());
        return entity;
    }
}
