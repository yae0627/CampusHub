package com.campushub.campusbackend.application.content.dto.response;

import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 发布资讯响应。
 */
public class CreateInformationResponse {
    private Long contentId;
    private String title;
    private Long authorId;
    private String status;
    private LocalDateTime createdDate;
    private List<ImageItemResponse> images;

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public List<ImageItemResponse> getImages() {
        return images;
    }

    public void setImages(List<ImageItemResponse> images) {
        this.images = images;
    }
}

