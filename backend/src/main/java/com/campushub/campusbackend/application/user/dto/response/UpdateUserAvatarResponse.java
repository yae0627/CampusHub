package com.campushub.campusbackend.application.user.dto.response;

/**
 * 用户头像更新响应。
 */
public class UpdateUserAvatarResponse {
    private String userId;
    private String avatarUrl;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}

