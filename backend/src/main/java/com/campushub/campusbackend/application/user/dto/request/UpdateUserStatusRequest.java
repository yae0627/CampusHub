package com.campushub.campusbackend.application.user.dto.request;

import com.campushub.campusbackend.domain.user.enums.UserStatus;

/**
 * 用户状态修改请求。
 */
public class UpdateUserStatusRequest {
    private UserStatus status;
    private String reason;

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

