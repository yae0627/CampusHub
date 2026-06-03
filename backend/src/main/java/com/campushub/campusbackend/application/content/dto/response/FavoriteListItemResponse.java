package com.campushub.campusbackend.application.content.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 收藏列表条目响应。
 */
public class FavoriteListItemResponse {
    private Long favoriteId;
    private Long contentId;
    private String contentType;
    private String title;
    private String description;
    private Long authorId;
    private String authorName;
    private Long viewCount;
    private Long favoriteCount;
    private String status;
    private List<String> tags;
    private BigDecimal reward;
    private LocalDateTime deadline;
    private String campus;
    private String location;
    private Long likeCount;
    private Long commentCount;
    private LocalDateTime contentCreatedDate;
    private LocalDateTime favoriteCreatedDate;

    public Long getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(Long favoriteId) {
        this.favoriteId = favoriteId;
    }

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public Long getViewCount() {
        return viewCount;
    }

    public void setViewCount(Long viewCount) {
        this.viewCount = viewCount;
    }

    public Long getFavoriteCount() {
        return favoriteCount;
    }

    public void setFavoriteCount(Long favoriteCount) {
        this.favoriteCount = favoriteCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public BigDecimal getReward() {
        return reward;
    }

    public void setReward(BigDecimal reward) {
        this.reward = reward;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount;
    }

    public Long getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Long commentCount) {
        this.commentCount = commentCount;
    }

    public LocalDateTime getContentCreatedDate() {
        return contentCreatedDate;
    }

    public void setContentCreatedDate(LocalDateTime contentCreatedDate) {
        this.contentCreatedDate = contentCreatedDate;
    }

    public LocalDateTime getFavoriteCreatedDate() {
        return favoriteCreatedDate;
    }

    public void setFavoriteCreatedDate(LocalDateTime favoriteCreatedDate) {
        this.favoriteCreatedDate = favoriteCreatedDate;
    }
}

