package com.campushub.campusbackend.application.communication.service;

import com.campushub.campusbackend.application.communication.dto.request.SendMessageRequest;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;

/**
 * 消息应用服务接口。
 */
public interface MessageApplicationService {

    /**
     * 发送消息。
     * 如果会话不存在则自动创建，消息类型默认 TEXT。
     *
     * @param senderId 发送者 ID
     * @param request  消息内容
     * @return 消息响应
     */
    MessageResponse sendMessage(Long senderId, SendMessageRequest request);

    /**
     * 标记单条消息已读。
     *
     * @param messageId 消息 ID
     * @param userId    当前用户 ID
     */
    void markAsRead(Long messageId, Long userId);

    /**
     * 撤回消息（2 分钟内，仅发送者可操作）。
     *
     * @param messageId 消息 ID
     * @param userId    当前用户 ID
     */
    void recallMessage(Long messageId, Long userId);

    /**
     * 删除消息（仅对自己隐藏，软删除）。
     *
     * @param messageId 消息 ID
     * @param userId    当前用户 ID
     */
    void deleteMessage(Long messageId, Long userId);

    /**
     * 获取当前用户所有会话的未读消息总数。
     *
     * @param userId 当前用户 ID
     * @return 未读数量
     */
    UnreadCountResponse getUnreadCount(Long userId);
}
