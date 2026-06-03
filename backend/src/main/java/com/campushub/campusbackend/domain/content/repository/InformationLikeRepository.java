package com.campushub.campusbackend.domain.content.repository;

/**
 * 资讯点赞仓储接口。
 */
public interface InformationLikeRepository {

    /**
     * 检查指定用户是否已对指定资讯点赞。
     *
     * @param userId 用户ID
     * @param contentId 资讯内容ID
     * @return true 表示已点赞
     */
    boolean existsByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 保存点赞记录。
     *
     * @param userId 用户ID
     * @param contentId 资讯内容ID
     */
    void save(Long userId, Long contentId);

    /**
     * 删除指定用户对资讯的点赞。
     *
     * @param userId 用户ID
     * @param contentId 资讯内容ID
     */
    void deleteByUserIdAndContentId(Long userId, Long contentId);

    /**
     * 统计指定资讯的点赞数。
     *
     * @param contentId 资讯内容ID
     * @return 点赞总数
     */
    long countByContentId(Long contentId);
}
