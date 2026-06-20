package com.campushub.campusbackend.application.communication.impl;

import com.campushub.campusbackend.application.communication.dto.request.GetOrCreateConversationRequest;
import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.communication.model.Conversation;
import com.campushub.campusbackend.domain.communication.repository.ConversationRepository;
import com.campushub.campusbackend.domain.communication.repository.MessageRepository;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationApplicationServiceImplTest {

    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ImageRepository imageRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ConversationApplicationServiceImpl service;

    // === getConversations ===

    @Test
    void getConversations_empty_shouldReturnEmptyList() {
        when(conversationRepository.findByUserId(10L, null, 1, 200)).thenReturn(List.of());

        List<ConversationResponse> result = service.getConversations(10L, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getConversations_shouldReturnResponses() {
        Conversation c = Conversation.create(10L, 20L);
        c.setConversationId(1L);
        c.setLastMessageTime(java.time.LocalDateTime.now());

        when(conversationRepository.findByUserId(10L, null, 1, 200)).thenReturn(List.of(c));
        when(userRepository.findAllByIds(List.of(20L))).thenReturn(List.of(createUser(20L, "Other")));
        when(messageRepository.countUnreadByConversationIdAndReceiverId(1L, 10L)).thenReturn(2);

        List<ConversationResponse> result = service.getConversations(10L, null);

        assertFalse(result.isEmpty());
        assertEquals(1L, result.get(0).getConversationId());
        assertEquals(20L, result.get(0).getParticipantId());
        assertEquals("Other", result.get(0).getParticipantName());
        assertEquals(2, result.get(0).getUnreadCount());
    }

    // === getConversationMessages ===

    @Test
    void getConversationMessages_notFound_shouldThrow() {
        when(conversationRepository.existsById(1L)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.getConversationMessages(1L, 10L, 1, 20));
        assertEquals(ErrorCode.CONVERSATION_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void getConversationMessages_shouldReturnPaged() {
        when(conversationRepository.existsById(1L)).thenReturn(true);
        when(messageRepository.findByConversationId(1L, 10L, 1, 20)).thenReturn(List.of());
        when(messageRepository.countByConversationId(1L, 10L)).thenReturn(0L);

        MessagePageResponse response = service.getConversationMessages(1L, 10L, 1, 20);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
        assertTrue(response.getItems().isEmpty());
    }

    @Test
    void getConversationMessages_invalidPage_shouldDefault() {
        when(conversationRepository.existsById(1L)).thenReturn(true);
        when(messageRepository.findByConversationId(1L, 10L, 1, 20)).thenReturn(List.of());
        when(messageRepository.countByConversationId(1L, 10L)).thenReturn(0L);

        assertDoesNotThrow(() -> service.getConversationMessages(1L, 10L, 0, 0));
    }

    // === markConversationRead ===

    @Test
    void markConversationRead_notFound_shouldThrow() {
        when(conversationRepository.existsById(1L)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.markConversationRead(1L, 10L));
        assertEquals(ErrorCode.CONVERSATION_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void markConversationRead_success_shouldMark() {
        when(conversationRepository.existsById(1L)).thenReturn(true);
        when(messageRepository.markAllReadInConversation(1L, 10L)).thenReturn(3);
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        assertDoesNotThrow(() -> service.markConversationRead(1L, 10L));
    }

    // === getOrCreateConversation ===

    @Test
    void getOrCreateConversation_invalidParticipant_shouldThrow() {
        GetOrCreateConversationRequest request = new GetOrCreateConversationRequest();
        request.setParticipantId(10L);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.getOrCreateConversation(10L, request));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void getOrCreateConversation_new_shouldCreate() {
        GetOrCreateConversationRequest request = new GetOrCreateConversationRequest();
        request.setParticipantId(20L);

        when(conversationRepository.findByUserIds(10L, 20L)).thenReturn(Optional.empty());
        doAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setConversationId(5L);
            return null;
        }).when(conversationRepository).save(any(Conversation.class));
        when(userRepository.findById(20L)).thenReturn(Optional.of(createUser(20L, "Other")));

        ConversationResponse response = service.getOrCreateConversation(10L, request);

        assertEquals(5L, response.getConversationId());
        assertEquals(20L, response.getParticipantId());
        assertEquals("Other", response.getParticipantName());
    }

    @Test
    void getOrCreateConversation_existing_shouldReturn() {
        GetOrCreateConversationRequest request = new GetOrCreateConversationRequest();
        request.setParticipantId(20L);

        Conversation c = Conversation.create(10L, 20L);
        c.setConversationId(3L);

        when(conversationRepository.findByUserIds(10L, 20L)).thenReturn(Optional.of(c));
        when(userRepository.findById(20L)).thenReturn(Optional.of(createUser(20L, "Other")));

        ConversationResponse response = service.getOrCreateConversation(10L, request);

        assertEquals(3L, response.getConversationId());
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setNickname(name);
        user.setAvatarUrl("http://example.com/avatar" + id + ".png");
        return user;
    }
}
