package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentType;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 收藏领域实体。
 */
public class Favorite {
    private Long favoriteId;
    private Long userId;
    private Long contentId;
    private ContentType contentType;
    private LocalDateTime createdDate;

    /**
     * 创建收藏实例，记录当前时间为创建时间。
     */
    public Favorite() {
        this.createdDate = LocalDateTime.now();
    }

    /**
     * 静态工厂方法，创建指定用户对内容的收藏。
     *
     * @param userId 用户ID
     * @param contentId 内容ID
     * @param contentType 内容类型
     * @return 新创建的收藏实例
     */
    public static Favorite create(Long userId, Long contentId, ContentType contentType) {
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setContentId(contentId);
        favorite.setContentType(contentType);
        return favorite;
    }

    public Long getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(Long favoriteId) {
        this.favoriteId = favoriteId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = Objects.requireNonNull(userId, "userId cannot be null");
    }

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = Objects.requireNonNull(contentId, "contentId cannot be null");
    }

    public ContentType getContentType() {
        return contentType;
    }

    public void setContentType(ContentType contentType) {
        this.contentType = Objects.requireNonNull(contentType, "contentType cannot be null");
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }
}

