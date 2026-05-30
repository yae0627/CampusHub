package com.campushub.campusbackend.application.comment.impl;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentLikeResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.comment.enums.CommentStatus;
import com.campushub.campusbackend.domain.comment.enums.CommentTargetType;
import com.campushub.campusbackend.domain.comment.model.Comment;
import com.campushub.campusbackend.domain.comment.repository.CommentLikeRepository;
import com.campushub.campusbackend.domain.comment.repository.CommentRepository;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentApplicationServiceImplTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private ContentRepository contentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CommentLikeRepository commentLikeRepository;

    @InjectMocks
    private CommentApplicationServiceImpl service;

    // === createComment ===

    @Test
    void createComment_contentTarget_shouldIncrementCommentCount() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.existsById(100L)).thenReturn(true);

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "Nice post!", null);

        CreateCommentResponse response = service.createComment(10L, request);

        assertNotNull(response);
        assertEquals("CONTENT", response.getTargetType());
        verify(commentRepository).save(any(Comment.class));
        verify(contentRepository).incrementCommentCount(100L);
    }

    @Test
    void createComment_reply_shouldNotIncrementCommentCount() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.existsById(100L)).thenReturn(true);
        when(commentRepository.existsById(1L)).thenReturn(true);

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "reply text", 1L);

        CreateCommentResponse response = service.createComment(10L, request);

        assertNotNull(response);
        verify(contentRepository, never()).incrementCommentCount(anyLong());
    }

    @Test
    void createComment_disputeTarget_shouldNotCheckContent() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        CreateCommentRequest request = createCommentRequest(200L, "DISPUTE", "dispute comment", null);

        CreateCommentResponse response = service.createComment(10L, request);

        assertNotNull(response);
        verify(contentRepository, never()).existsById(anyLong());
        verify(contentRepository, never()).incrementCommentCount(anyLong());
    }

    @Test
    void createComment_nullRequest_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createComment(10L, null));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void createComment_blankText_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.existsById(100L)).thenReturn(true);

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "", null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createComment(10L, request));
        assertEquals(ErrorCode.COMMENT_CONTENT_BLANK.getCode(), ex.getCode());
    }

    @Test
    void createComment_textTooLong_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.existsById(100L)).thenReturn(true);

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "a".repeat(501), null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createComment(10L, request));
        assertEquals(ErrorCode.COMMENT_CONTENT_TOO_LONG.getCode(), ex.getCode());
    }

    @Test
    void createComment_bannedUser_shouldThrow() {
        User bannedUser = TestDataFactory.createBannedUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(bannedUser));

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "text", null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createComment(10L, request));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void createComment_contentNotFound_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.existsById(100L)).thenReturn(false);

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "text", null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createComment(10L, request));
        assertEquals(ErrorCode.CONTENT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void createComment_parentCommentNotFound_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.existsById(100L)).thenReturn(true);
        when(commentRepository.existsById(99L)).thenReturn(false);

        CreateCommentRequest request = createCommentRequest(100L, "CONTENT", "text", 99L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createComment(10L, request));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    // === listComments ===

    @Test
    void listComments_shouldReturnPaginatedResponse() {
        when(contentRepository.existsById(100L)).thenReturn(true);
        when(commentRepository.findTopLevelByTarget(eq(100L), eq("CONTENT"), eq(1), eq(10))).thenReturn(List.of());
        when(commentRepository.countTopLevelByTarget(100L, "CONTENT")).thenReturn(0L);

        CommentPageResponse response = service.listComments(100L, "CONTENT", 1, 10);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
        assertTrue(response.getItems().isEmpty());
    }

    @Test
    void listComments_nonPositiveParams_shouldDefault() {
        when(contentRepository.existsById(100L)).thenReturn(true);
        when(commentRepository.findTopLevelByTarget(eq(100L), eq("CONTENT"), anyInt(), anyInt())).thenReturn(List.of());
        when(commentRepository.countTopLevelByTarget(anyLong(), anyString())).thenReturn(0L);

        assertDoesNotThrow(() -> service.listComments(100L, "CONTENT", 0, 0));
    }

    @Test
    void listComments_contentNotFound_shouldThrow() {
        when(contentRepository.existsById(100L)).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.listComments(100L, "CONTENT", 1, 10));
    }

    @Test
    void listComments_disputeTarget_shouldNotCheckContent() {
        when(commentRepository.findTopLevelByTarget(eq(200L), eq("DISPUTE"), anyInt(), anyInt())).thenReturn(List.of());
        when(commentRepository.countTopLevelByTarget(200L, "DISPUTE")).thenReturn(0L);

        assertDoesNotThrow(() -> service.listComments(200L, "DISPUTE", 1, 10));
    }

    // === listReplies ===

    @Test
    void listReplies_shouldReturnReplies() {
        when(commentRepository.existsById(1L)).thenReturn(true);
        when(commentRepository.findRepliesByParentId(1L, 1, 10)).thenReturn(List.of());
        when(commentRepository.countRepliesByParentId(1L)).thenReturn(0L);

        CommentPageResponse response = service.listReplies(1L, 1, 10);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    @Test
    void listReplies_nullParentCommentId_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.listReplies(null, 1, 10));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void listReplies_parentCommentNotFound_shouldThrow() {
        when(commentRepository.existsById(1L)).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.listReplies(1L, 1, 10));
    }

    // === deleteComment ===

    @Test
    void deleteComment_owner_shouldSoftDelete() {
        User user = TestDataFactory.createNormalUser(10L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));

        service.deleteComment(10L, 1L);

        assertEquals(CommentStatus.DELETED, comment.getStatus());
        verify(commentRepository).save(comment);
        verify(contentRepository).decrementCommentCount(comment.getTargetId());
    }

    @Test
    void deleteComment_admin_shouldSoftDelete() {
        User adminUser = TestDataFactory.createAdminUser(1L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));

        service.deleteComment(1L, 1L);

        assertEquals(CommentStatus.DELETED, comment.getStatus());
    }

    @Test
    void deleteComment_nonOwnerNonAdmin_shouldThrow() {
        User otherUser = TestDataFactory.createNormalUser(30L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(30L)).thenReturn(Optional.of(otherUser));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteComment(30L, 1L));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === likeComment ===

    @Test
    void likeComment_new_shouldSaveAndIncrement() {
        User user = TestDataFactory.createNormalUser(10L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentLikeRepository.existsByCommentIdAndUserId(1L, 10L)).thenReturn(false);

        CommentLikeResponse response = service.likeComment(10L, 1L);

        assertNotNull(response);
        assertEquals(1L, response.getCommentId());
        verify(commentLikeRepository).save(1L, 10L);
        verify(commentRepository).incrementLikeCount(1L);
    }

    @Test
    void likeComment_alreadyLiked_shouldNotSaveAgain() {
        User user = TestDataFactory.createNormalUser(10L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentLikeRepository.existsByCommentIdAndUserId(1L, 10L)).thenReturn(true);

        CommentLikeResponse response = service.likeComment(10L, 1L);

        assertNotNull(response);
        verify(commentLikeRepository, never()).save(anyLong(), anyLong());
        verify(commentRepository, never()).incrementLikeCount(anyLong());
    }

    // === unlikeComment ===

    @Test
    void unlikeComment_existing_shouldDeleteAndDecrement() {
        User user = TestDataFactory.createNormalUser(10L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentLikeRepository.existsByCommentIdAndUserId(1L, 10L)).thenReturn(true);

        CommentLikeResponse response = service.unlikeComment(10L, 1L);

        assertNotNull(response);
        verify(commentLikeRepository).deleteByCommentIdAndUserId(1L, 10L);
        verify(commentRepository).decrementLikeCount(1L);
    }

    @Test
    void unlikeComment_notLiked_shouldNotThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        Comment comment = createComment(1L, 10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentLikeRepository.existsByCommentIdAndUserId(1L, 10L)).thenReturn(false);

        assertDoesNotThrow(() -> service.unlikeComment(10L, 1L));
        verify(commentLikeRepository, never()).deleteByCommentIdAndUserId(anyLong(), anyLong());
    }

    // === helpers ===

    private CreateCommentRequest createCommentRequest(Long targetId, String targetType, String text, Long parentCommentId) {
        CreateCommentRequest request = new CreateCommentRequest();
        request.setTargetId(targetId);
        request.setTargetType(targetType);
        request.setText(text);
        request.setParentCommentId(parentCommentId);
        return request;
    }

    private Comment createComment(Long commentId, Long authorId) {
        Comment comment = Comment.create(CommentTargetType.CONTENT, 100L, authorId, null, "Test comment");
        comment.setCommentId(commentId);
        return comment;
    }
}
