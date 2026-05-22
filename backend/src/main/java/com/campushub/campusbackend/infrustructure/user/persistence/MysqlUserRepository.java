package com.campushub.campusbackend.infrustructure.user.persistence;

import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrustructure.user.jpa.SpringDataUserJpaRepository;
import com.campushub.campusbackend.infrustructure.user.jpa.UserJpaEntity;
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
    public User save(User user) {
        UserJpaEntity saved = jpaRepository.save(toEntity(user));
        return toDomain(saved);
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
        return user;
    }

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
        return entity;
    }
}
