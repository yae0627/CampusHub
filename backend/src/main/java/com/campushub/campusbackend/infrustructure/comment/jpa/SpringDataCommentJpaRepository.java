package com.campushub.campusbackend.infrustructure.comment.jpa;

import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 评论仓储。
 */
public interface SpringDataCommentJpaRepository extends JpaRepository<CommentJpaEntity, Long> {

    Page<CommentJpaEntity> findByTargetTypeAndTargetIdAndParentCommentIdIsNull(
        CommentTargetType targetType,
        Long targetId,
        Pageable pageable
    );

    long countByTargetTypeAndTargetIdAndParentCommentIdIsNull(CommentTargetType targetType, Long targetId);

    Page<CommentJpaEntity> findByParentCommentId(Long parentCommentId, Pageable pageable);

    long countByParentCommentId(Long parentCommentId);
}

