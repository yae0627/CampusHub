package com.campushub.campusbackend.domain.content.repository;

import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.content.dto.request.InformationListQuery;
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
}
