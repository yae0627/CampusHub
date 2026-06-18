package com.campushub.campusbackend.application.communication.impl;

import com.campushub.campusbackend.application.communication.dto.request.GetOrCreateConversationRequest;
import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.communication.service.ConversationApplicationService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 会话应用服务实现。
 */
@Service
public class ConversationApplicationServiceImpl implements ConversationApplicationService {

    private static final Logger logger = LoggerFactory.getLogger(ConversationApplicationServiceImpl.class);

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ConversationApplicationServiceImpl(ConversationRepository conversationRepository,
                                               MessageRepository messageRepository,
                                               UserRepository userRepository,
                                               ImageRepository imageRepository,
                                               SimpMessagingTemplate messagingTemplate) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public List<ConversationResponse> getConversations(Long currentUserId, String keyword) {
        List<Conversation> conversations = conversationRepository.findByUserId(currentUserId, keyword, 1, 200);
        if (conversations.isEmpty()) {
            return List.of();
        }

        // 批量加载对方用户信息
        List<Long> participantIds = conversations.stream()
            .map(c -> c.getOtherParticipantId(currentUserId))
            .toList();
        Map<Long, User> userMap = userRepository.findAllByIds(participantIds).stream()
            .collect(Collectors.toMap(User::getUserId, Function.identity()));

        // 批量加载最后消息内容
        Map<Long, String> lastMsgMap = conversations.stream()
            .filter(c -> c.getLastMessageId() != null)
            .collect(Collectors.toMap(Conversation::getConversationId,
                c -> messageRepository.findById(c.getLastMessageId())
                    .map(msg -> msg.getType() == MessageType.IMAGE ? "[图片]" : msg.getContent())
                    .orElse("")));

        List<ConversationResponse> responses = new ArrayList<>();
        for (Conversation c : conversations) {
            ConversationResponse r = new ConversationResponse();
            r.setConversationId(c.getConversationId());
            Long otherId = c.getOtherParticipantId(currentUserId);
            r.setParticipantId(otherId);

            User other = userMap.get(otherId);
            if (other != null) {
                r.setParticipantName(other.getNickname());
                r.setParticipantAvatar(other.getAvatarUrl());
            }

            String lastMsg = lastMsgMap.getOrDefault(c.getConversationId(), "");
            r.setLastMessage(lastMsg);
            r.setLastMessageTime(c.getLastMessageTime());
            r.setUnreadCount(messageRepository.countUnreadByConversationIdAndReceiverId(
                c.getConversationId(), currentUserId));

            responses.add(r);
        }
        return responses;
    }

    @Override
    public MessagePageResponse getConversationMessages(Long conversationId, Long currentUserId,
                                                         int pageNum, int pageSize) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND);
        }

        int safePage = pageNum <= 0 ? 1 : pageNum;
        int safePageSize = pageSize <= 0 ? 20 : pageSize;

        List<Message> messages = messageRepository.findByConversationId(
            conversationId, currentUserId, safePage, safePageSize);
        long total = messageRepository.countByConversationId(conversationId, currentUserId);

        // 批量加载发送者信息
        List<Long> senderIds = messages.stream().map(Message::getSenderId).distinct().toList();
        Map<Long, User> userMap = userRepository.findAllByIds(senderIds).stream()
            .collect(Collectors.toMap(User::getUserId, Function.identity()));

        // 批量加载图片详情
        List<Long> allImageIds = messages.stream()
            .flatMap(m -> m.getImageIds().stream()).distinct().toList();
        Map<Long, Image> imageMap = allImageIds.isEmpty() ? Map.of()
            : imageRepository.findAllByIds(allImageIds).stream()
                .collect(Collectors.toMap(Image::getImageId, Function.identity()));

        List<MessageResponse> items = new ArrayList<>();
        for (Message msg : messages) {
            items.add(toMessageResponse(msg, userMap, imageMap));
        }

        MessagePageResponse response = new MessagePageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPageNum(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    @Transactional
    public void markConversationRead(Long conversationId, Long currentUserId) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND);
        }
        int count = messageRepository.markAllReadInConversation(conversationId, currentUserId);
        logger.info("会话消息已全部标读: conversationId={}, userId={}, count={}",
            conversationId, currentUserId, count);

        pushUnreadCount(currentUserId);
    }

    @Override
    @Transactional
    public ConversationResponse getOrCreateConversation(Long currentUserId, GetOrCreateConversationRequest request) {
        Long participantId = request.getParticipantId();
        if (participantId == null || participantId.equals(currentUserId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "无效的参与者");
        }

        Conversation conversation = conversationRepository.findByUserIds(currentUserId, participantId)
            .orElseGet(() -> {
                Conversation c = Conversation.create(currentUserId, participantId);
                conversationRepository.save(c);
                return c;
            });

        User other = userRepository.findById(participantId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        ConversationResponse response = new ConversationResponse();
        response.setConversationId(conversation.getConversationId());
        response.setParticipantId(participantId);
        response.setParticipantName(other.getNickname());
        response.setParticipantAvatar(other.getAvatarUrl());
        response.setUnreadCount(0);
        return response;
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

    private MessageResponse toMessageResponse(Message msg, Map<Long, User> userMap, Map<Long, Image> imageMap) {
        MessageResponse r = new MessageResponse();
        r.setMessageId(msg.getMessageId());
        r.setSenderId(msg.getSenderId());
        r.setContent(msg.getContent());
        r.setType(msg.getType().name());
        r.setIsRead(msg.getIsRead());
        r.setSendTime(msg.getSendTime());
        r.setIsRecalled(msg.getIsRecalled());

        User sender = userMap.get(msg.getSenderId());
        if (sender != null) {
            r.setSenderName(sender.getNickname());
            r.setSenderAvatar(sender.getAvatarUrl());
        }

        // 映射图片
        List<Long> imageIds = msg.getImageIds();
        if (imageIds != null && !imageIds.isEmpty()) {
            List<ImageItemResponse> images = new ArrayList<>();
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
                images.add(item);
            }
            r.setImages(images);
        }
        return r;
    }
}
