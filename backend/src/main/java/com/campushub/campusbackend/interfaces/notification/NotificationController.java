package com.campushub.campusbackend.interfaces.notification;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.notification.dto.response.NotificationResponse;
import com.campushub.campusbackend.application.notification.dto.response.UnreadCountResponse;
import com.campushub.campusbackend.application.notification.service.NotificationApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通知接口。
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationApplicationService notificationApplicationService;
    private final AuthContextService authContextService;

    public NotificationController(NotificationApplicationService notificationApplicationService,
                                   AuthContextService authContextService) {
        this.notificationApplicationService = notificationApplicationService;
        this.authContextService = authContextService;
    }

    /**
     * 获取系统通知列表。
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications(
        @RequestParam(name = "type", required = false) String type,
        @RequestParam(name = "isRead", required = false) Boolean isRead,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        List<NotificationResponse> notifications =
            notificationApplicationService.getNotifications(currentUserId, type, isRead);
        return ResponseEntity.ok(ApiResponse.success("获取通知列表成功", notifications));
    }

    /**
     * 获取未读通知数量（必须在 /{notificationId}/read 之前定义，避免路径冲突）。
     */
    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> getUnreadCount(
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        UnreadCountResponse response = notificationApplicationService.getUnreadCount(currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取未读数量成功", response));
    }

    /**
     * 标记全部通知已读（必须在 /{notificationId}/read 之前定义，避免路径冲突）。
     */
    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        notificationApplicationService.markAllAsRead(currentUserId);
        return ResponseEntity.ok(ApiResponse.success("全部标记已读", null));
    }

    /**
     * 标记单个通知已读。
     */
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
        @PathVariable Long notificationId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        notificationApplicationService.markAsRead(notificationId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("标记已读成功", null));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
