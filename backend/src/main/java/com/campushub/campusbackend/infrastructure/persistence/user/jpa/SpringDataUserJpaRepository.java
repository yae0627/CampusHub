package com.campushub.campusbackend.infrastructure.persistence.user.jpa;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data JPA 用户仓储。
 */
public interface SpringDataUserJpaRepository extends JpaRepository<UserJpaEntity, Long>, JpaSpecificationExecutor<UserJpaEntity> {
    /**
     * 根据学号查询用户。
     *
     * @param studentId 学号
     * @return 用户 Optional
     */
    Optional<UserJpaEntity> findByStudentId(String studentId);

    /**
     * 判断指定学号是否已被注册。
     *
     * @param studentId 学号
     * @return 如果已存在返回 true，否则返回 false
     */
    boolean existsByStudentId(String studentId);
}
