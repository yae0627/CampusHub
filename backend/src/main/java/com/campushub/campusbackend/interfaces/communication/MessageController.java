package com.campushub.campusbackend.interfaces.communication;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.communication.dto.request.SendMessageRequest;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.communication.service.MessageApplicationService;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息接口。
 */
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageApplicationService messageService;
    private final AuthContextService authContextService;

    public MessageController(MessageApplicationService messageService,
                              AuthContextService authContextService) {
        this.messageService = messageService;
        this.authContextService = authContextService;
    }

    /** 发送消息。 */
    @PostMapping
    public ResponseEntity<ApiResponse<MessageResponse>> sendMessage(
        @RequestBody SendMessageRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        MessageResponse response = messageService.sendMessage(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("发送成功", response));
    }

    /** 标记单条消息已读。 */
    @PatchMapping("/{messageId}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(
        @PathVariable Long messageId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        messageService.markAsRead(messageId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("标记已读成功", null));
    }

    /** 撤回消息。 */
    @PatchMapping("/{messageId}/recall")
    public ResponseEntity<ApiResponse<Void>> recallMessage(
        @PathVariable Long messageId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        messageService.recallMessage(messageId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("消息撤回成功", null));
    }

    /** 删除消息。 */
    @DeleteMapping("/{messageId}")
    public ResponseEntity<ApiResponse<Void>> deleteMessage(
        @PathVariable Long messageId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        messageService.deleteMessage(messageId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("消息已删除", null));
    }

    /** 获取未读消息总数。 */
    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> getUnreadCount(
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        UnreadCountResponse response = messageService.getUnreadCount(currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取未读数成功", response));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
