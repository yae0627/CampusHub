package com.campushub.campusbackend.domain.image.repository;

import com.campushub.campusbackend.domain.image.model.Image;
import java.util.List;
import java.util.Optional;

/**
 * 图片仓储接口。
 */
public interface ImageRepository {

    /**
     * 根据ID查询图片。
     *
     * @param imageId 图片ID
     * @return 图片实体，不存在时返回空
     */
    Optional<Image> findById(Long imageId);

    /**
     * 保存图片。
     *
     * @param image 图片实体
     */
    void save(Image image);

    /**
     * 根据ID删除图片。
     *
     * @param imageId 图片ID
     */
    void deleteById(Long imageId);

    /**
     * 批量查询图片。
     *
     * @param imageIds 图片ID列表
     * @return 图片列表
     */
    List<Image> findAllByIds(List<Long> imageIds);
}
