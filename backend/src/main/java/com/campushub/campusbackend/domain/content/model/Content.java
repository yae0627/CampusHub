package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentStatus;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 内容领域基类。
 */
public abstract class Content {
    private Long contentId;
    private ContentType contentType;
    private Long authorId;
    private String title;
    private String description;
    private List<Long> imageIds = new ArrayList<>();
    private Long viewCount;
    private Long favoriteCount;
    private Long commentCount;
    private ContentStatus status;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;

    /**
     * 创建指定类型的内容实例，初始为已发布状态。
     *
     * @param contentType 内容类型
     */
    protected Content(ContentType contentType) {
        this.contentType = Objects.requireNonNull(contentType, "contentType cannot be null");
        this.status = ContentStatus.PUBLISHED;
        this.viewCount = 0L;
        this.favoriteCount = 0L;
        this.commentCount = 0L;
        this.createdDate = LocalDateTime.now();
        this.updatedDate = LocalDateTime.now();
    }

    /**
     * 收藏数加一。
     */
    public void increaseFavoriteCount() {
        this.favoriteCount = (favoriteCount == null ? 0L : favoriteCount) + 1;
    }

    /**
     * 收藏数减一，最低为0。
     */
    public void decreaseFavoriteCount() {
        long current = favoriteCount == null ? 0L : favoriteCount;
        this.favoriteCount = Math.max(0L, current - 1);
    }

    /**
     * 浏览数加一。
     */
    public void incrementViewCount() {
        this.viewCount = (viewCount == null ? 0L : viewCount) + 1;
    }

    /**
     * 评论数加一。
     */
    public void incrementCommentCount() {
        this.commentCount = (commentCount == null ? 0L : commentCount) + 1;
    }

    /**
     * 评论数减一，最低为0。
     */
    public void decrementCommentCount() {
        long current = commentCount == null ? 0L : commentCount;
        this.commentCount = Math.max(0L, current - 1);
    }

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public ContentType getContentType() {
        return contentType;
    }

    public void setContentType(ContentType contentType) {
        this.contentType = Objects.requireNonNull(contentType, "contentType cannot be null");
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = Objects.requireNonNull(authorId, "authorId cannot be null");
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireNonBlank(title, "title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = requireNonBlank(description, "description");
    }

    public List<Long> getImageIds() {
        return imageIds;
    }

    public void setImageIds(List<Long> imageIds) {
        this.imageIds = imageIds == null ? new ArrayList<>() : new ArrayList<>(imageIds);
    }

    public Long getViewCount() {
        return viewCount;
    }

    public void setViewCount(Long viewCount) {
        this.viewCount = viewCount == null ? 0L : viewCount;
    }

    public Long getFavoriteCount() {
        return favoriteCount;
    }

    public void setFavoriteCount(Long favoriteCount) {
        this.favoriteCount = favoriteCount == null ? 0L : favoriteCount;
    }

    public Long getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Long commentCount) {
        this.commentCount = commentCount == null ? 0L : commentCount;
    }

    public ContentStatus getStatus() {
        return status;
    }

    public void setStatus(ContentStatus status) {
        this.status = status == null ? ContentStatus.PUBLISHED : status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
    }

    protected String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value;
    }
}

