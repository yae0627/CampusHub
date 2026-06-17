package com.campushub.campusbackend.application.content.dto.response;

/**
 * 资讯点赞响应。
 */
public class LikeResponse {
    private Long contentId;
    private Long likeCount;

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount;
    }
}

