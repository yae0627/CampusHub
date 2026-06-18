package com.campushub.campusbackend.application.communication.impl;

import com.campushub.campusbackend.application.communication.dto.request.SendMessageRequest;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.communication.service.MessageApplicationService;
import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.domain.communication.model.Conversation;
import com.campushub.campusbackend.domain.communication.model.Message;
import com.campushub.campusbackend.domain.communication.repository.ConversationRepository;
import com.campushub.campusbackend.domain.communication.repository.MessageRepository;
import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 消息应用服务实现。
 */
@Service
public class MessageApplicationServiceImpl implements MessageApplicationService {

    private static final Logger logger = LoggerFactory.getLogger(MessageApplicationServiceImpl.class);
    private static final int RECALL_TIMEOUT_MINUTES = 2;

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public MessageApplicationServiceImpl(MessageRepository messageRepository,
                                          ConversationRepository conversationRepository,
                                          UserRepository userRepository,
                                          ImageRepository imageRepository,
                                          SimpMessagingTemplate messagingTemplate) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    @Transactional
    public MessageResponse sendMessage(Long senderId, SendMessageRequest request) {
        Long receiverId = request.getParticipantId();
        if (Objects.equals(senderId, receiverId)) {
            throw new BusinessException(ErrorCode.MESSAGE_SELF_NOT_ALLOWED);
        }

        // 查找或创建会话
        Conversation conversation = conversationRepository.findByUserIds(senderId, receiverId)
            .orElseGet(() -> {
                Conversation c = Conversation.create(senderId, receiverId);
                conversationRepository.save(c);
                return c;
            });

        // 验证图片 ID
        List<Long> validatedImageIds = validateImageIds(request.getImageIds());

        // 创建消息
        MessageType type = MessageType.TEXT;
        if (request.getType() != null) {
            try {
                type = MessageType.valueOf(request.getType().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // 非法类型默认 TEXT
            }
        }

        // 自动检测：无文本但有图片时设为 IMAGE 类型
        boolean hasContent = request.getContent() != null && !request.getContent().isBlank();
        if (!hasContent && !validatedImageIds.isEmpty()) {
            type = MessageType.IMAGE;
        }

        String content = hasContent ? request.getContent() : "";
        Message message = new Message();
        message.setConversationId(conversation.getConversationId());
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setType(type);
        message.setImageIds(validatedImageIds);
        messageRepository.save(message);

        // 更新会话最后消息
        conversationRepository.updateLastMessage(conversation.getConversationId(),
            message.getMessageId(), message.getSendTime());

        // WebSocket 推送给接收方
        pushToReceiver(receiverId, message);

        // 返回消息
        MessageResponse response = toResponse(message, senderId);
        response.setConversationId(conversation.getConversationId());
        return response;
    }

    @Override
    @Transactional
    public void markAsRead(Long messageId, Long userId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND));

        if (!Objects.equals(userId, message.getReceiverId())) {
            throw new BusinessException(ErrorCode.MESSAGE_ACCESS_DENIED);
        }

        message.markAsRead();
        messageRepository.save(message);

        pushUnreadCount(userId);
    }

    @Override
    @Transactional
    public void recallMessage(Long messageId, Long userId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND));

        if (!Objects.equals(userId, message.getSenderId())) {
            throw new BusinessException(ErrorCode.MESSAGE_RECALL_NOT_SENDER);
        }
        if (message.getIsRecalled()) {
            throw new BusinessException(ErrorCode.MESSAGE_ALREADY_RECALLED);
        }
        if (message.getSendTime().plusMinutes(RECALL_TIMEOUT_MINUTES).isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.MESSAGE_RECALL_TIMEOUT);
        }

        message.recall();
        messageRepository.save(message);

        // WebSocket 通知双方消息已撤回
        pushRecallNotification(message);
    }

    @Override
    @Transactional
    public void deleteMessage(Long messageId, Long userId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND));

        if (Objects.equals(userId, message.getSenderId())) {
            message.deleteBySender();
        } else if (Objects.equals(userId, message.getReceiverId())) {
            message.deleteByReceiver();
        } else {
            throw new BusinessException(ErrorCode.MESSAGE_ACCESS_DENIED);
        }

        messageRepository.save(message);
    }

    @Override
    public UnreadCountResponse getUnreadCount(Long userId) {
        int count = messageRepository.countUnreadByReceiverId(userId);
        return new UnreadCountResponse(count);
    }

    private void pushToReceiver(Long receiverId, Message message) {
        try {
            User sender = userRepository.findById(message.getSenderId()).orElse(null);
            MessageResponse r = toResponse(message, message.getSenderId());
            if (sender != null) {
                r.setSenderName(sender.getNickname());
                r.setSenderAvatar(sender.getAvatarUrl());
            }
            r.setConversationId(message.getConversationId());

            messagingTemplate.convertAndSendToUser(
                receiverId.toString(), "/queue/messages", r);

            // 推送未读数
            int unread = messageRepository.countUnreadByReceiverId(receiverId);
            messagingTemplate.convertAndSendToUser(
                receiverId.toString(), "/queue/unread-count",
                new UnreadCountResponse(unread));
        } catch (Exception e) {
            logger.warn("WebSocket 消息推送失败: receiverId={}", receiverId, e);
        }
    }

    private void pushRecallNotification(Message message) {
        try {
            MessageResponse r = toResponse(message, 0L);
            // 通知发送者
            messagingTemplate.convertAndSendToUser(
                message.getSenderId().toString(), "/queue/messages", r);
            // 通知接收者
            messagingTemplate.convertAndSendToUser(
                message.getReceiverId().toString(), "/queue/messages", r);
        } catch (Exception e) {
            logger.warn("WebSocket 撤回推送失败: messageId={}", message.getMessageId(), e);
        }
    }

    private void pushUnreadCount(Long userId) {
        try {
            int unread = messageRepository.countUnreadByReceiverId(userId);
            messagingTemplate.convertAndSendToUser(
                userId.toString(), "/queue/unread-count",
                new UnreadCountResponse(unread));
        } catch (Exception e) {
            logger.warn("推送未读数失败: userId={}", userId, e);
        }
    }

    private MessageResponse toResponse(Message message, Long currentUserId) {
        MessageResponse r = new MessageResponse();
        r.setMessageId(message.getMessageId());
        r.setSenderId(message.getSenderId());
        r.setContent(message.getContent());
        r.setType(message.getType().name());
        r.setIsRead(message.getIsRead());
        r.setSendTime(message.getSendTime());
        r.setIsRecalled(message.getIsRecalled());
        r.setImages(toImageResponses(message.getImageIds()));
        return r;
    }

    private List<Long> validateImageIds(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        List<Long> deduped = imageIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Image> found = imageRepository.findAllByIds(deduped);
        if (found.size() != deduped.size()) {
            throw new BusinessException(ErrorCode.IMAGE_NOT_FOUND);
        }
        return imageIds.stream().filter(Objects::nonNull).toList();
    }

    private List<ImageItemResponse> toImageResponses(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Image> imageMap = imageRepository.findAllByIds(imageIds).stream()
            .collect(Collectors.toMap(Image::getImageId, img -> img));
        List<ImageItemResponse> items = new ArrayList<>();
        for (Long imageId : imageIds) {
            Image image = imageMap.get(imageId);
            if (image == null) continue;
            ImageItemResponse item = new ImageItemResponse();
            item.setImageId(image.getImageId());
            item.setUrl(image.getUrl());
            item.setName(image.getName());
            item.setSize(image.getSize());
            item.setMimeType(image.getMimeType());
            item.setDescription(image.getDescription());
            item.setUploadedDate(image.getUploadedDate());
            items.add(item);
        }
        return items;
    }
}
