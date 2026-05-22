package com.campushub.campusbackend.domain.comment.repository;

import com.campushub.campusbackend.domain.comment.model.Comment;
import java.util.List;
import java.util.Optional;

/**
 * 评论仓储接口。
 */
public interface CommentRepository {

    Optional<Comment> findById(Long commentId);

    List<Comment> findTopLevelByTarget(Long targetId, String targetType, int page, int pageSize);

    List<Comment> findRepliesByParentId(Long parentCommentId, int page, int pageSize);

    long countTopLevelByTarget(Long targetId, String targetType);

    long countRepliesByParentId(Long parentCommentId);

    void save(Comment comment);

    void deleteById(Long commentId);

    boolean existsById(Long commentId);
}

