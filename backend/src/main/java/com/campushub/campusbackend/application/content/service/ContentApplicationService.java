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

    CreateDemandResponse publishDemand(Long currentUserId, CreateDemandRequest request);

    CreateInformationResponse publishInformation(Long currentUserId, CreateInformationRequest request);

    DemandDetailResponse getDemandDetail(Long contentId);

    InformationDetailResponse getInformationDetail(Long contentId);

    DemandPageResponse listDemands(DemandListQuery query);

    InformationPageResponse listInformation(InformationListQuery query);

    FavoriteResponse addFavorite(Long currentUserId, Long contentId);

    void removeFavorite(Long currentUserId, Long contentId);

    FavoritePageResponse listFavorites(Long currentUserId, FavoriteListQuery query);

    void deleteDemand(Long currentUserId, Long contentId);

    void deleteInformation(Long currentUserId, Long contentId);

    LikeResponse likeInformation(Long currentUserId, Long contentId);

    LikeResponse unlikeInformation(Long currentUserId, Long contentId);
}
