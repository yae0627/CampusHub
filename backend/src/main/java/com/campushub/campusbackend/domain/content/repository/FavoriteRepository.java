package com.campushub.campusbackend.domain.content.repository;

import com.campushub.campusbackend.application.content.dto.request.FavoriteListQuery;
import com.campushub.campusbackend.domain.content.model.Favorite;
import java.util.List;
import java.util.Optional;

/**
 * 收藏仓储接口。
 */
public interface FavoriteRepository {

    /**
     * 根据用户ID和内容ID查询收藏。
     *
     * @param userId 用户ID
     * @param contentId 内容ID
     * @return 收藏实体，不存在时返回空
     */
    Optional<Favorite> findByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 分页查询指定用户的收藏列表。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @return 收藏列表
     */
    List<Favorite> findByUserId(Long userId, FavoriteListQuery query);

    /**
     * 统计指定用户的收藏数。
     *
     * @param userId 用户ID
     * @param contentType 内容类型过滤，可为空
     * @return 收藏总数
     */
    long countByUserId(Long userId, String contentType);

    /**
     * 保存收藏记录。
     *
     * @param favorite 收藏实体
     */
    void save(Favorite favorite);

    /**
     * 删除指定用户对内容的收藏。
     *
     * @param userId 用户ID
     * @param contentId 内容ID
     */
    void deleteByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 检查指定用户是否已收藏指定内容。
     *
     * @param userId 用户ID
     * @param contentId 内容ID
     * @return true 表示已收藏
     */
    boolean existsByUserIdAndContentId(Long userId, Long contentId);
}
