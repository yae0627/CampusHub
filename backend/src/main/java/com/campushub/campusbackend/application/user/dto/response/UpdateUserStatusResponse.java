package com.campushub.campusbackend.application.user.dto.response;

import com.campushub.campusbackend.domain.user.enums.UserStatus;
import java.time.LocalDateTime;

/**
 * 用户状态修改响应。
 */
public class UpdateUserStatusResponse {
    private String userId;
    private String nickname;
    private UserStatus status;
    private LocalDateTime updatedDate;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }
}

