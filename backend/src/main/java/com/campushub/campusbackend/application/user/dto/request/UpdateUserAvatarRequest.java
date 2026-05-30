package com.campushub.campusbackend.application.user.dto.request;

/**
 * 用户头像更新请求。
 */
public class UpdateUserAvatarRequest {
    private Long imageId;

    public Long getImageId() {
        return imageId;
    }

    public void setImageId(Long imageId) {
        this.imageId = imageId;
    }
}

