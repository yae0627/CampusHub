package com.campushub.campusbackend.infrastructure.persistence.comment.persistence;

import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import com.campushub.campusbackend.domain.comment.model.Comment;
import com.campushub.campusbackend.domain.comment.repository.CommentRepository;
import com.campushub.campusbackend.infrastructure.persistence.comment.jpa.CommentJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.comment.jpa.SpringDataCommentJpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的评论仓储实现。
 */
@Repository
@Primary
public class MysqlCommentRepository implements CommentRepository {
    private final SpringDataCommentJpaRepository jpaRepository;

    public MysqlCommentRepository(SpringDataCommentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Comment> findById(Long commentId) {
        return jpaRepository.findById(commentId).map(this::toDomain);
    }

    @Override
    public List<Comment> findTopLevelByTarget(Long targetId, String targetType, int page, int pageSize) {
        CommentTargetType type = parseTargetType(targetType);
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 10 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize, Sort.by(Sort.Direction.ASC, "createdDate"));
        return jpaRepository.findByTargetTypeAndTargetIdAndParentCommentIdIsNull(type, targetId, pageable)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public List<Comment> findRepliesByParentId(Long parentCommentId, int page, int pageSize) {
        int safePage = Math.max(page - 1, 0);
        int safePageSize = pageSize <= 0 ? 10 : pageSize;
        Pageable pageable = PageRequest.of(safePage, safePageSize, Sort.by(Sort.Direction.ASC, "createdDate"));
        return jpaRepository.findByParentCommentId(parentCommentId, pageable)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public long countTopLevelByTarget(Long targetId, String targetType) {
        CommentTargetType type = parseTargetType(targetType);
        return jpaRepository.countByTargetTypeAndTargetIdAndParentCommentIdIsNull(type, targetId);
    }

    @Override
    public long countRepliesByParentId(Long parentCommentId) {
        return jpaRepository.countByParentCommentId(parentCommentId);
    }

    @Override
    public void save(Comment comment) {
        CommentJpaEntity saved = jpaRepository.save(toEntity(comment));
        comment.setCommentId(saved.getCommentId());
    }

    @Override
    public void deleteById(Long commentId) {
        jpaRepository.deleteById(commentId);
    }

    @Override
    public boolean existsById(Long commentId) {
        return jpaRepository.existsById(commentId);
    }

    @Override
    public void incrementLikeCount(Long commentId) {
        jpaRepository.incrementLikeCount(commentId);
    }

    @Override
    public void decrementLikeCount(Long commentId) {
        jpaRepository.decrementLikeCount(commentId);
    }

    /**
     * 将 JPA 实体转换为评论领域模型。
     *
     * @param entity 评论 JPA 实体
     * @return 评论领域模型
     */
    private Comment toDomain(CommentJpaEntity entity) {
        Comment comment = new Comment();
        comment.setCommentId(entity.getCommentId());
        comment.setTargetType(entity.getTargetType());
        comment.setTargetId(entity.getTargetId());
        comment.setAuthorId(entity.getAuthorId());
        comment.setParentCommentId(entity.getParentCommentId());
        comment.setText(entity.getText());
        comment.setLikeCount(entity.getLikeCount());
        comment.setStatus(entity.getStatus());
        comment.setCreatedDate(entity.getCreatedDate());
        comment.setUpdatedDate(entity.getUpdatedDate());
        return comment;
    }

    /**
     * 将评论领域模型转换为 JPA 实体。
     *
     * @param comment 评论领域模型
     * @return 评论 JPA 实体
     */
    private CommentJpaEntity toEntity(Comment comment) {
        CommentJpaEntity entity = new CommentJpaEntity();
        entity.setCommentId(comment.getCommentId());
        entity.setTargetType(comment.getTargetType());
        entity.setTargetId(comment.getTargetId());
        entity.setAuthorId(comment.getAuthorId());
        entity.setParentCommentId(comment.getParentCommentId());
        entity.setText(comment.getText());
        entity.setLikeCount(comment.getLikeCount());
        entity.setStatus(comment.getStatus());
        entity.setCreatedDate(defaultDate(comment.getCreatedDate()));
        entity.setUpdatedDate(defaultDate(comment.getUpdatedDate()));
        return entity;
    }

    /**
     * 将字符串类型的目标类型解析为枚举，为空时默认返回 CONTENT。
     *
     * @param targetType 目标类型字符串
     * @return 评论目标类型枚举
     */
    private CommentTargetType parseTargetType(String targetType) {
        if (targetType == null) {
            return CommentTargetType.CONTENT;
        }
        return CommentTargetType.valueOf(targetType.trim().toUpperCase(Locale.ROOT));
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }
}

