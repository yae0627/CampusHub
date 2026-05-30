package com.campushub.campusbackend.domain.content.repository;

import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.content.dto.request.InformationListQuery;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.model.InformationContent;
import java.util.List;
import java.util.Optional;

/**
 * 内容仓储接口。
 */
public interface ContentRepository {

    /**
     * 根据ID查询需求内容。
     *
     * @param contentId 内容ID
     * @return 需求内容实体，不存在时返回空
     */
    Optional<DemandContent> findDemandById(Long contentId);

    /**
     * 根据ID查询资讯内容。
     *
     * @param contentId 内容ID
     * @return 资讯内容实体，不存在时返回空
     */
    Optional<InformationContent> findInformationById(Long contentId);

    /**
     * 根据ID查询内容类型（单次查询，避免 resolveContentType 中的双重查询）。
     *
     * @param contentId 内容ID
     * @return 内容类型，不存在时返回空
     */
    Optional<ContentType> findContentTypeById(Long contentId);

    /**
     * 根据查询条件分页查询需求列表。
     *
     * @param query 查询条件
     * @return 需求内容列表
     */
    List<DemandContent> findDemands(DemandListQuery query);

    /**
     * 根据查询条件分页查询资讯列表。
     *
     * @param query 查询条件
     * @return 资讯内容列表
     */
    List<InformationContent> findInformation(InformationListQuery query);

    /**
     * 统计符合条件的需求总数。
     *
     * @param query 查询条件
     * @return 需求总数
     */
    long countDemands(DemandListQuery query);

    /**
     * 统计符合条件的资讯总数。
     *
     * @param query 查询条件
     * @return 资讯总数
     */
    long countInformation(InformationListQuery query);

    /**
     * 保存需求内容。
     *
     * @param demand 需求内容实体
     */
    void saveDemand(DemandContent demand);

    /**
     * 保存资讯内容。
     *
     * @param information 资讯内容实体
     */
    void saveInformation(InformationContent information);

    /**
     * 根据ID删除内容。
     *
     * @param contentId 内容ID
     */
    void deleteById(Long contentId);

    /**
     * 检查内容是否存在。
     *
     * @param contentId 内容ID
     * @return true 表示存在
     */
    boolean existsById(Long contentId);

    /**
     * 根据用户ID和查询条件分页查询需求列表。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @return 需求内容列表
     */
    List<DemandContent> findDemandsByUserId(Long userId, DemandListQuery query);

    /**
     * 根据用户ID和查询条件分页查询资讯列表。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @return 资讯内容列表
     */
    List<InformationContent> findInformationByUserId(Long userId, InformationListQuery query);

    /**
     * 统计符合条件的指定用户的需求总数。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @return 需求总数
     */
    long countDemandsByUserId(Long userId, DemandListQuery query);

    /**
     * 统计符合条件的指定用户的资讯总数。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @return 资讯总数
     */
    long countInformationByUserId(Long userId, InformationListQuery query);

    /**
     * 根据ID列表批量查询需求内容。
     *
     * @param contentIds 内容ID列表
     * @return 需求内容列表
     */
    List<DemandContent> findAllDemandsByIds(List<Long> contentIds);

    // ===== 原子计数操作 =====

    void incrementLikeCount(Long contentId);
    void decrementLikeCount(Long contentId);
    void incrementCommentCount(Long contentId);
    void decrementCommentCount(Long contentId);
    void incrementFavoriteCount(Long contentId);
    void decrementFavoriteCount(Long contentId);
    void incrementViewCount(Long contentId);

    /**
     * 使用乐观锁原子性更新需求状态。
     * 仅当版本号匹配时才更新状态，防止并发冲突。
     *
     * @param demandId 需求ID
     * @param expectedStatus 期望的当前状态
     * @param newStatus 新状态
     * @param expectedVersion 期望的版本号
     * @return 更新的行数（0 表示版本冲突，1 表示成功）
     */
    int updateDemandStatusWithVersion(Long demandId, 
                                       com.campushub.campusbackend.domain.content.enums.DemandStatus expectedStatus,
                                       com.campushub.campusbackend.domain.content.enums.DemandStatus newStatus, 
                                       Long expectedVersion);
}
