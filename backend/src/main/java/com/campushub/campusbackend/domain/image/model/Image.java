package com.campushub.campusbackend.domain.image.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 图片领域实体。
 */
public class Image {
    private Long imageId;
    private Long uploaderId;
    private String url;
    private String name;
    private Long size;
    private String mimeType;
    private String description;
    private LocalDateTime uploadedDate;

    /**
     * 创建图片实例，记录当前时间为上传时间。
     */
    public Image() {
        this.uploadedDate = LocalDateTime.now();
    }

    /**
     * 静态工厂方法，创建上传图片实例。
     *
     * @param uploaderId 上传者ID
     * @param url 图片URL
     * @param name 图片名称
     * @param size 文件大小（字节）
     * @param mimeType 文件MIME类型
     * @param description 图片描述
     * @return 新创建的图片实例
     */
    public static Image uploadImage(Long uploaderId, String url, String name, Long size, String mimeType, String description) {
        Image image = new Image();
        image.setUploaderId(uploaderId);
        image.setUrl(url);
        image.setName(name);
        image.setSize(size);
        image.setMimeType(mimeType);
        image.setDescription(description);
        return image;
    }

    /**
     * 校验是否为合法的图片类型。
     *
     * @return true 表示 MIME 类型以 image/ 开头
     */
    public boolean isValidImageType() {
        return mimeType != null && mimeType.toLowerCase().startsWith("image/");
    }

    /**
     * 计算文件大小，单位MB。
     *
     * @return 文件大小（MB），如果 size 为空则返回 null
     */
    public Double getFileSizeInMB() {
        if (size == null) {
            return null;
        }
        return size / 1024.0 / 1024.0;
    }

    public Long getImageId() {
        return imageId;
    }

    public void setImageId(Long imageId) {
        this.imageId = imageId;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = Objects.requireNonNull(uploaderId, "uploaderId cannot be null");
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = requireNonBlank(url, "url");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireNonBlank(name, "name");
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = Objects.requireNonNull(size, "size cannot be null");
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = requireNonBlank(mimeType, "mimeType");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getUploadedDate() {
        return uploadedDate;
    }

    public void setUploadedDate(LocalDateTime uploadedDate) {
        this.uploadedDate = uploadedDate == null ? LocalDateTime.now() : uploadedDate;
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value;
    }
}

