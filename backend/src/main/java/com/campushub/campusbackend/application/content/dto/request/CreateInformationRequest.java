package com.campushub.campusbackend.application.content.dto.request;

import java.util.List;

/**
 * 发布资讯请求。
 */
public class CreateInformationRequest {
    private String title;
    private String description;
    private List<String> tags;
    private List<Long> imageIds;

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

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public List<Long> getImageIds() {
        return imageIds;
    }

    public void setImageIds(List<Long> imageIds) {
        this.imageIds = imageIds;
    }
}

