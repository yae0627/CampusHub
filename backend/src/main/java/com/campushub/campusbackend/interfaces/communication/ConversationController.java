package com.campushub.campusbackend.interfaces.communication;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.communication.dto.request.GetOrCreateConversationRequest;
import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import com.campushub.campusbackend.application.communication.service.ConversationApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 会话接口。
 */
@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationApplicationService conversationService;
    private final AuthContextService authContextService;

    public ConversationController(ConversationApplicationService conversationService,
                                   AuthContextService authContextService) {
        this.conversationService = conversationService;
        this.authContextService = authContextService;
    }

    /** 获取或创建与指定参与者的会话。 */
    @PostMapping
    public ResponseEntity<ApiResponse<ConversationResponse>> getOrCreateConversation(
        @RequestBody GetOrCreateConversationRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        ConversationResponse response = conversationService.getOrCreateConversation(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("获取会话成功", response));
    }

    /** 获取会话列表。 */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> getConversations(
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        List<ConversationResponse> conversations =
            conversationService.getConversations(currentUserId, keyword);
        return ResponseEntity.ok(ApiResponse.success("获取会话列表成功", conversations));
    }

    /** 获取会话消息列表。 */
    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<ApiResponse<MessagePageResponse>> getMessages(
        @PathVariable Long conversationId,
        @RequestParam(name = "pageNum", defaultValue = "1") int pageNum,
        @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        MessagePageResponse response = conversationService.getConversationMessages(
            conversationId, currentUserId, pageNum, pageSize);
        return ResponseEntity.ok(ApiResponse.success("获取消息列表成功", response));
    }

    /** 标记会话全部已读。 */
    @PatchMapping("/{conversationId}/read-all")
    public ResponseEntity<ApiResponse<Void>> markConversationRead(
        @PathVariable Long conversationId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        conversationService.markConversationRead(conversationId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("标记已读成功", null));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
