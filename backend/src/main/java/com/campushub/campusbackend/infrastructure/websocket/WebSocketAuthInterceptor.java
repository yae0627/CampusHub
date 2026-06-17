package com.campushub.campusbackend.infrastructure.websocket;

import com.campushub.campusbackend.domain.user.service.TokenService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * WebSocket STOMP 连接认证拦截器。
 * 在 CONNECT 帧中校验 JWT Token，并将用户 ID 设置到会话中。
 */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketAuthInterceptor.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenService tokenService;

    public WebSocketAuthInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = extractToken(accessor);
            if (token != null && tokenService.validateToken(token)) {
                Long userId = tokenService.resolveUserId(token);
                if (userId != null) {
                    // 将用户 ID 设为 principal，SimpMessagingTemplate.convertAndSendToUser 会用到
                    accessor.setUser(new StompPrincipal(userId.toString()));
                    logger.debug("WebSocket 认证成功: userId={}", userId);
                    return message;
                }
            }
            logger.warn("WebSocket 认证失败，拒绝连接");
            throw new IllegalArgumentException("WebSocket 认证失败：Token 无效或已过期");
        }
        return message;
    }

    private String extractToken(StompHeaderAccessor accessor) {
        List<String> authHeaders = accessor.getNativeHeader("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty()) {
            String header = authHeaders.get(0);
            if (header.startsWith(BEARER_PREFIX)) {
                return header.substring(BEARER_PREFIX.length()).trim();
            }
            return header.trim();
        }
        // 也支持从登录凭据（login/passcode）中传递 token
        String login = accessor.getLogin();
        if (login != null && !login.isBlank()) {
            return login.trim();
        }
        return null;
    }
}
