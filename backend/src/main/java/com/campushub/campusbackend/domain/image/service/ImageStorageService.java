package com.campushub.campusbackend.domain.image.service;

import com.campushub.campusbackend.domain.image.model.Image;

/**
 * 图片存储服务接口，抽象物理存储细节。
 */
public interface ImageStorageService {

    /**
     * 存储图片内容，返回可访问的URL路径。
     *
     * @param fileName 文件名
     * @param mimeType 文件MIME类型
     * @param content 文件二进制内容
     * @return 图片可访问URL
     */
    String store(String fileName, String mimeType, byte[] content);

    /**
     * 删除已存储的图片。
     *
     * @param image 图片实体
     */
    void delete(Image image);
}
