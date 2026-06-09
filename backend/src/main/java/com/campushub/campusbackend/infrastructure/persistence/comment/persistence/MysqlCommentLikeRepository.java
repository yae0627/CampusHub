package com.campushub.campusbackend.infrastructure.persistence.comment.persistence;

import com.campushub.campusbackend.domain.comment.repository.CommentLikeRepository;
import com.campushub.campusbackend.infrastructure.persistence.comment.jpa.CommentLikeJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.comment.jpa.SpringDataCommentLikeJpaRepository;

import java.time.LocalDateTime;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的评论点赞仓储实现。
 */
@Repository
@Primary
public class MysqlCommentLikeRepository implements CommentLikeRepository {
    private final SpringDataCommentLikeJpaRepository jpaRepository;

    public MysqlCommentLikeRepository(SpringDataCommentLikeJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsByCommentIdAndUserId(Long commentId, Long userId) {
        return jpaRepository.existsByCommentIdAndUserId(commentId, userId);
    }

    @Override
    public void save(Long commentId, Long userId) {
        CommentLikeJpaEntity entity = new CommentLikeJpaEntity();
        entity.setCommentId(commentId);
        entity.setUserId(userId);
        entity.setCreatedDate(LocalDateTime.now());
        jpaRepository.save(entity);
    }

    @Override
    public void deleteByCommentIdAndUserId(Long commentId, Long userId) {
        jpaRepository.deleteByCommentIdAndUserId(commentId, userId);
    }

    @Override
    public long countByCommentId(Long commentId) {
        return jpaRepository.countByCommentId(commentId);
    }
}

