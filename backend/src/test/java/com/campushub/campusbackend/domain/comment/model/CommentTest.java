package com.campushub.campusbackend.domain.comment.model;

import com.campushub.campusbackend.domain.comment.enums.CommentStatus;
import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommentTest {

    @Test
    void create_shouldInitializeWithCorrectFields() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 10L, null, "Great post!");

        assertEquals(CommentTargetType.CONTENT, comment.getTargetType());
        assertEquals(100L, comment.getTargetId());
        assertEquals(10L, comment.getAuthorId());
        assertNull(comment.getParentCommentId());
        assertEquals("Great post!", comment.getText());
        assertEquals(0L, comment.getLikeCount());
        assertEquals(CommentStatus.ACTIVE, comment.getStatus());
        assertNotNull(comment.getCreatedDate());
    }

    @Test
    void create_withParentComment_shouldSetParent() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 20L, 1L, "reply");

        assertEquals(1L, comment.getParentCommentId());
        assertEquals(20L, comment.getAuthorId());
    }

    @Test
    void like_shouldIncrementLikeCount() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 10L, null, "text");

        comment.like();
        assertEquals(1L, comment.getLikeCount());

        comment.like();
        assertEquals(2L, comment.getLikeCount());
    }

    @Test
    void unlike_shouldDecrementLikeCount() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 10L, null, "text");
        comment.like();
        comment.like();

        comment.unlike();
        assertEquals(1L, comment.getLikeCount());
    }

    @Test
    void unlike_atZero_shouldNotGoBelowZero() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 10L, null, "text");

        comment.unlike();
        assertEquals(0L, comment.getLikeCount());
    }

    @Test
    void markDeleted_shouldChangeStatus() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 10L, null, "text");

        comment.markDeleted();

        assertEquals(CommentStatus.DELETED, comment.getStatus());
    }

    @Test
    void setText_blank_shouldThrow() {
        Comment comment = new Comment();
        assertThrows(IllegalArgumentException.class, () -> comment.setText(""));
        assertThrows(IllegalArgumentException.class, () -> comment.setText(null));
    }

    @Test
    void like_withNullLikeCount_shouldStartFromZero() {
        Comment comment = new Comment();
        comment.setLikeCount(null);

        comment.like();
        assertEquals(1L, comment.getLikeCount());
    }

    @Test
    void unlike_withNullLikeCount_shouldStayAtZero() {
        Comment comment = new Comment();
        comment.setLikeCount(null);

        comment.unlike();
        assertEquals(0L, comment.getLikeCount());
    }
}
