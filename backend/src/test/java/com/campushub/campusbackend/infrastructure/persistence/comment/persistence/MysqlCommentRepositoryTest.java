package com.campushub.campusbackend.infrastructure.persistence.comment.persistence;

import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import com.campushub.campusbackend.domain.comment.model.Comment;
import com.campushub.campusbackend.domain.comment.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(MysqlCommentRepository.class)
class MysqlCommentRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    private Comment savedComment;

    @BeforeEach
    void setUp() {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, 10L, null, "Test comment");
        commentRepository.save(comment);
        savedComment = comment;
    }

    @Test
    void save_shouldPersistAndAssignId() {
        assertNotNull(savedComment.getCommentId());
        assertEquals("Test comment", savedComment.getText());
    }

    @Test
    void findById_existing_shouldReturnComment() {
        Optional<Comment> result = commentRepository.findById(savedComment.getCommentId());
        assertTrue(result.isPresent());
        assertEquals("Test comment", result.get().getText());
    }

    @Test
    void findTopLevelByTarget_shouldReturnTopLevel() {
        List<Comment> comments = commentRepository.findTopLevelByTarget(100L, "CONTENT", 1, 10);

        assertFalse(comments.isEmpty());
        assertNull(comments.get(0).getParentCommentId());
    }

    @Test
    void countTopLevelByTarget_shouldReturnCount() {
        long count = commentRepository.countTopLevelByTarget(100L, "CONTENT");
        assertTrue(count >= 1);
    }

    @Test
    void findRepliesByParentId_shouldReturnReplies() {
        Comment reply = Comment.create(CommentTargetType.CONTENT, 100L, 20L, savedComment.getCommentId(), "reply");
        commentRepository.save(reply);

        List<Comment> replies = commentRepository.findRepliesByParentId(savedComment.getCommentId(), 1, 10);

        assertFalse(replies.isEmpty());
        assertEquals(savedComment.getCommentId(), replies.get(0).getParentCommentId());
    }

    @Test
    void countRepliesByParentId_shouldReturnCount() {
        long count = commentRepository.countRepliesByParentId(savedComment.getCommentId());
        assertTrue(count >= 0);
    }

    @Test
    void existsById_shouldReturnTrue() {
        assertTrue(commentRepository.existsById(savedComment.getCommentId()));
    }

    @Test
    void deleteById_shouldRemoveComment() {
        commentRepository.deleteById(savedComment.getCommentId());
        assertFalse(commentRepository.existsById(savedComment.getCommentId()));
    }
}
