package com.campushub.campusbackend.application.image.service;

import com.campushub.campusbackend.application.image.dto.request.UploadImageRequest;
import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;

/**
 * 图片应用服务接口。
 */
public interface ImageApplicationService {

    /**
     * 上传图片。
     *
     * @param request 上传请求
     * @param currentUserId 当前用户ID
     * @return 上传结果
     */
    ImageItemResponse upload(UploadImageRequest request, Long currentUserId);

    /**
     * 根据ID获取图片信息。
     *
     * @param imageId 图片ID
     * @param currentUserId 当前用户ID
     * @return 图片信息
     */
    ImageItemResponse getById(Long imageId, Long currentUserId);

    /**
     * 删除图片。
     *
     * @param imageId 图片ID
     * @param currentUserId 当前用户ID
     */
    void delete(Long imageId, Long currentUserId);
}
