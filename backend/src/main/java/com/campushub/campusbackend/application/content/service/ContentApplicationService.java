package com.campushub.campusbackend.application.content.service;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.content.dto.request.FavoriteListQuery;
import com.campushub.campusbackend.application.content.dto.request.InformationListQuery;
import com.campushub.campusbackend.application.content.dto.response.CreateDemandResponse;
import com.campushub.campusbackend.application.content.dto.response.CreateInformationResponse;
import com.campushub.campusbackend.application.content.dto.response.DemandDetailResponse;
import com.campushub.campusbackend.application.content.dto.response.DemandPageResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoritePageResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoriteResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationDetailResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationPageResponse;
import com.campushub.campusbackend.application.content.dto.response.LikeResponse;

/**
 * 内容应用服务接口。
 */
public interface ContentApplicationService {

    /**
     * 发布需求。
     *
     * @param currentUserId 当前用户ID
     * @param request 需求内容请求
     * @return 发布结果
     */
    CreateDemandResponse publishDemand(Long currentUserId, CreateDemandRequest request);

    /**
     * 发布资讯。
     *
     * @param currentUserId 当前用户ID
     * @param request 资讯内容请求
     * @return 发布结果
     */
    CreateInformationResponse publishInformation(Long currentUserId, CreateInformationRequest request);

    /**
     * 获取需求详情。
     *
     * @param contentId 内容ID
     * @param currentUserId 当前用户ID，可选（用于获取收藏状态）
     * @return 需求详情
     */
    DemandDetailResponse getDemandDetail(Long contentId, Long currentUserId);

    /**
     * 获取资讯详情。
     *
     * @param contentId 内容ID
     * @param currentUserId 当前用户ID，可选（用于获取收藏状态）
     * @return 资讯详情
     */
    InformationDetailResponse getInformationDetail(Long contentId, Long currentUserId);

    /**
     * 分页查询需求列表。
     *
     * @param query 查询条件
     * @param currentUserId 当前用户ID，可选（用于获取收藏状态）
     * @return 需求分页数据
     */
    DemandPageResponse listDemands(DemandListQuery query, Long currentUserId);

    /**
     * 分页查询指定用户发布的需求列表。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @param currentUserId 当前用户ID，可选（用于获取收藏状态）
     * @return 需求分页数据
     */
    DemandPageResponse listUserDemands(Long userId, DemandListQuery query, Long currentUserId);

    /**
     * 分页查询资讯列表。
     *
     * @param query 查询条件
     * @param currentUserId 当前用户ID，可选（用于获取点赞/收藏状态）
     * @return 资讯分页数据
     */
    InformationPageResponse listInformation(InformationListQuery query, Long currentUserId);

    /**
     * 分页查询指定用户发布的资讯列表。
     *
     * @param userId 用户ID
     * @param query 查询条件
     * @param currentUserId 当前用户ID，可选（用于获取点赞/收藏状态）
     * @return 资讯分页数据
     */
    InformationPageResponse listUserInformation(Long userId, InformationListQuery query, Long currentUserId);

    /**
     * 添加收藏。
     *
     * @param currentUserId 当前用户ID
     * @param contentId 内容ID
     * @return 收藏结果
     */
    FavoriteResponse addFavorite(Long currentUserId, Long contentId);

    /**
     * 取消收藏。
     *
     * @param currentUserId 当前用户ID
     * @param contentId 内容ID
     */
    void removeFavorite(Long currentUserId, Long contentId);

    /**
     * 分页查询收藏列表。
     *
     * @param currentUserId 当前用户ID
     * @param query 查询条件
     * @return 收藏分页数据
     */
    FavoritePageResponse listFavorites(Long currentUserId, FavoriteListQuery query);

    /**
     * 分页查询指定用户的收藏列表（供其他用户查看）。
     *
     * @param userId 目标用户ID
     * @param query 查询条件
     * @return 收藏分页数据
     */
    FavoritePageResponse listUserFavorites(Long userId, FavoriteListQuery query);

    /**
     * 删除需求。
     *
     * @param currentUserId 当前用户ID
     * @param contentId 内容ID
     */
    void deleteDemand(Long currentUserId, Long contentId);

    /**
     * 删除资讯。
     *
     * @param currentUserId 当前用户ID
     * @param contentId 内容ID
     */
    void deleteInformation(Long currentUserId, Long contentId);

    /**
     * 点赞资讯。
     *
     * @param currentUserId 当前用户ID
     * @param contentId 内容ID
     * @return 点赞结果
     */
    LikeResponse likeInformation(Long currentUserId, Long contentId);

    /**
     * 取消点赞资讯。
     *
     * @param currentUserId 当前用户ID
     * @param contentId 内容ID
     * @return 取消点赞结果
     */
    LikeResponse unlikeInformation(Long currentUserId, Long contentId);
}
