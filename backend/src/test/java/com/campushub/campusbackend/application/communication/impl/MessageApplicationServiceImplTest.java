package com.campushub.campusbackend.application.communication.impl;

import com.campushub.campusbackend.application.communication.dto.request.SendMessageRequest;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.communication.model.Conversation;
import com.campushub.campusbackend.domain.communication.model.Message;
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

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageApplicationServiceImplTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ImageRepository imageRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private MessageApplicationServiceImpl service;

    // === sendMessage ===

    @Test
    void sendMessage_selfMessage_shouldThrow() {
        SendMessageRequest request = new SendMessageRequest();
        request.setParticipantId(10L);
        request.setContent("Hello");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.sendMessage(10L, request));
        assertEquals(ErrorCode.MESSAGE_SELF_NOT_ALLOWED.getCode(), ex.getCode());
    }

    @Test
    void sendMessage_newConversation_shouldCreate() {
        SendMessageRequest request = new SendMessageRequest();
        request.setParticipantId(20L);
        request.setContent("Hello");

        Conversation conversation = Conversation.create(10L, 20L);
        conversation.setConversationId(1L);

        when(conversationRepository.findByUserIds(10L, 20L)).thenReturn(Optional.empty());
        doAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setConversationId(1L);
            return null;
        }).when(conversationRepository).save(any(Conversation.class));
        doAnswer(inv -> {
            Message msg = inv.getArgument(0);
            msg.setMessageId(100L);
            return null;
        }).when(messageRepository).save(any(Message.class));
        doNothing().when(conversationRepository).updateLastMessage(anyLong(), anyLong(), any());
        when(userRepository.findById(10L)).thenReturn(Optional.of(createUser(10L, "Sender")));
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        MessageResponse response = service.sendMessage(10L, request);

        assertNotNull(response);
        assertEquals(1L, response.getConversationId());
        assertEquals("Hello", response.getContent());
    }

    @Test
    void sendMessage_existingConversation_shouldReuse() {
        SendMessageRequest request = new SendMessageRequest();
        request.setParticipantId(20L);
        request.setContent("Hi");

        Conversation conversation = Conversation.create(10L, 20L);
        conversation.setConversationId(5L);

        when(conversationRepository.findByUserIds(10L, 20L)).thenReturn(Optional.of(conversation));
        doAnswer(inv -> {
            Message msg = inv.getArgument(0);
            msg.setMessageId(101L);
            return null;
        }).when(messageRepository).save(any(Message.class));
        doNothing().when(conversationRepository).updateLastMessage(anyLong(), anyLong(), any());
        when(userRepository.findById(10L)).thenReturn(Optional.of(createUser(10L, "Sender")));
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        MessageResponse response = service.sendMessage(10L, request);

        assertEquals(5L, response.getConversationId());
    }

    // === markAsRead ===

    @Test
    void markAsRead_success_shouldUpdate() {
        Message message = Message.create(1L, 20L, 10L, "Hello");
        message.setMessageId(100L);

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));
        doAnswer(inv -> null).when(messageRepository).save(any(Message.class));
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        service.markAsRead(100L, 10L);

        assertTrue(message.getIsRead());
    }

    @Test
    void markAsRead_notReceiver_shouldThrow() {
        Message message = Message.create(1L, 20L, 10L, "Hello");
        message.setMessageId(100L);

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.markAsRead(100L, 30L));
        assertEquals(ErrorCode.MESSAGE_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void markAsRead_notFound_shouldThrow() {
        when(messageRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.markAsRead(100L, 10L));
    }

    // === recallMessage ===

    @Test
    void recallMessage_success_shouldRecall() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);
        message.setSendTime(LocalDateTime.now());

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));
        doAnswer(inv -> null).when(messageRepository).save(any(Message.class));
        doNothing().when(messagingTemplate).convertAndSendToUser(anyString(), anyString(), any());

        service.recallMessage(100L, 10L);

        assertTrue(message.getIsRecalled());
    }

    @Test
    void recallMessage_notSender_shouldThrow() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.recallMessage(100L, 20L));
        assertEquals(ErrorCode.MESSAGE_RECALL_NOT_SENDER.getCode(), ex.getCode());
    }

    @Test
    void recallMessage_alreadyRecalled_shouldThrow() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);
        message.recall();

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.recallMessage(100L, 10L));
        assertEquals(ErrorCode.MESSAGE_ALREADY_RECALLED.getCode(), ex.getCode());
    }

    @Test
    void recallMessage_timeout_shouldThrow() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);
        message.setSendTime(LocalDateTime.now().minusMinutes(5));

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.recallMessage(100L, 10L));
        assertEquals(ErrorCode.MESSAGE_RECALL_TIMEOUT.getCode(), ex.getCode());
    }

    // === deleteMessage ===

    @Test
    void deleteMessage_asSender_shouldSoftDelete() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));
        doAnswer(inv -> null).when(messageRepository).save(any(Message.class));

        service.deleteMessage(100L, 10L);

        assertTrue(message.getIsDeletedBySender());
        assertFalse(message.getIsDeletedByReceiver());
    }

    @Test
    void deleteMessage_asReceiver_shouldSoftDelete() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));
        doAnswer(inv -> null).when(messageRepository).save(any(Message.class));

        service.deleteMessage(100L, 20L);

        assertTrue(message.getIsDeletedByReceiver());
        assertFalse(message.getIsDeletedBySender());
    }

    @Test
    void deleteMessage_nonParty_shouldThrow() {
        Message message = Message.create(1L, 10L, 20L, "Hello");
        message.setMessageId(100L);

        when(messageRepository.findById(100L)).thenReturn(Optional.of(message));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteMessage(100L, 30L));
        assertEquals(ErrorCode.MESSAGE_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === getUnreadCount ===

    @Test
    void getUnreadCount_shouldReturnCount() {
        when(messageRepository.countUnreadByReceiverId(10L)).thenReturn(5);

        UnreadCountResponse response = service.getUnreadCount(10L);

        assertEquals(5, response.getUnreadCount());
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setNickname(name);
        user.setAvatarUrl("http://example.com/avatar" + id + ".png");
        return user;
    }
}
