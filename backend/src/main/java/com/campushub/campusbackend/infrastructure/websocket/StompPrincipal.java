package com.campushub.campusbackend.infrastructure.websocket;

import java.security.Principal;

/**
 * STOMP 会话中的用户标识，用于 convertAndSendToUser 路由。
 */
public class StompPrincipal implements Principal {

    private final String name;

    public StompPrincipal(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StompPrincipal)) return false;
        return name.equals(((StompPrincipal) o).name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}
