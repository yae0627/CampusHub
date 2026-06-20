package com.campushub.campusbackend.interfaces.content;

import com.campushub.campusbackend.application.common.AuthContextService;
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
import com.campushub.campusbackend.application.content.service.ContentApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内容接口。
 */
@RestController
@RequestMapping("/api")
public class ContentController {
    private final ContentApplicationService contentApplicationService;
    private final AuthContextService authContextService;

    public ContentController(ContentApplicationService contentApplicationService, AuthContextService authContextService) {
        this.contentApplicationService = contentApplicationService;
        this.authContextService = authContextService;
    }

    @PostMapping("/contents/demands")
    public ResponseEntity<ApiResponse<CreateDemandResponse>> publishDemand(
        @RequestBody CreateDemandRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateDemandResponse response = contentApplicationService.publishDemand(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("发布需求成功", response));
    }

    @PostMapping("/contents/information")
    public ResponseEntity<ApiResponse<CreateInformationResponse>> publishInformation(
        @RequestBody CreateInformationRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateInformationResponse response = contentApplicationService.publishInformation(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("发布信息成功", response));
    }

    @GetMapping("/contents/demands")
    public ResponseEntity<ApiResponse<DemandPageResponse>> listDemands(
        @RequestParam(name = "campus", required = false) String campus,
        @RequestParam(name = "tag", required = false) String tag,
        @RequestParam(name = "sortBy", required = false) String sortBy,
        @RequestParam(name = "demandStatus", required = false) String demandStatus,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        DemandListQuery query = new DemandListQuery();
        query.setCampus(campus);
        query.setTag(tag);
        query.setSortBy(sortBy);
        query.setDemandStatus(demandStatus);
        if (page != null) {
            query.setPage(page);
        }
        if (pageSize != null) {
            query.setPageSize(Math.min(pageSize, 20));
        }
        Long currentUserId = resolveCurrentUserId(authorizationHeader);
        DemandPageResponse response = contentApplicationService.listDemands(query, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取需求列表成功", response));
    }

    @GetMapping("/contents/information")
    public ResponseEntity<ApiResponse<InformationPageResponse>> listInformation(
        @RequestParam(name = "tag", required = false) String tag,
        @RequestParam(name = "sortBy", required = false) String sortBy,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        InformationListQuery query = new InformationListQuery();
        query.setTag(tag);
        query.setSortBy(sortBy);
        if (page != null) {
            query.setPage(page);
        }
        if (pageSize != null) {
            query.setPageSize(Math.min(pageSize, 20));
        }
        Long currentUserId = resolveCurrentUserId(authorizationHeader);
        InformationPageResponse response = contentApplicationService.listInformation(query, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取信息列表成功", response));
    }

    @GetMapping("/users/{userId}/demands")
    public ResponseEntity<ApiResponse<DemandPageResponse>> listUserDemands(
        @PathVariable Long userId,
        @RequestParam(name = "campus", required = false) String campus,
        @RequestParam(name = "tag", required = false) String tag,
        @RequestParam(name = "sortBy", required = false) String sortBy,
        @RequestParam(name = "demandStatus", required = false) String demandStatus,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        DemandListQuery query = new DemandListQuery();
        query.setCampus(campus);
        query.setTag(tag);
        query.setSortBy(sortBy);
        query.setDemandStatus(demandStatus);
        if (page != null) {
            query.setPage(page);
        }
        if (pageSize != null) {
            query.setPageSize(Math.min(pageSize, 20));
        }
        Long currentUserId = resolveCurrentUserId(authorizationHeader);
        DemandPageResponse response = contentApplicationService.listUserDemands(userId, query, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取用户需求列表成功", response));
    }

    @GetMapping("/users/{userId}/information")
    public ResponseEntity<ApiResponse<InformationPageResponse>> listUserInformation(
        @PathVariable Long userId,
        @RequestParam(name = "tag", required = false) String tag,
        @RequestParam(name = "sortBy", required = false) String sortBy,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        InformationListQuery query = new InformationListQuery();
        query.setTag(tag);
        query.setSortBy(sortBy);
        if (page != null) {
            query.setPage(page);
        }
        if (pageSize != null) {
            query.setPageSize(Math.min(pageSize, 20));
        }
        Long currentUserId = resolveCurrentUserId(authorizationHeader);
        InformationPageResponse response = contentApplicationService.listUserInformation(userId, query, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取用户信息列表成功", response));
    }

    @GetMapping("/contents/demands/{contentId}")
    public ResponseEntity<ApiResponse<DemandDetailResponse>> getDemandDetail(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        // 尝试提取当前用户ID，如果没有则传null
        Long currentUserId = null;
        try {
            currentUserId = authContextService.resolve(authorizationHeader).getUserId();
        } catch (Exception e) {
            // 未登录时忽略异常，currentUserId保持为null
        }
        DemandDetailResponse response = contentApplicationService.getDemandDetail(contentId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取需求详情成功", response));
    }

    @GetMapping("/contents/information/{contentId}")
    public ResponseEntity<ApiResponse<InformationDetailResponse>> getInformationDetail(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        // 尝试提取当前用户ID，如果没有则传null
        Long currentUserId = null;
        try {
            currentUserId = authContextService.resolve(authorizationHeader).getUserId();
        } catch (Exception e) {
            // 未登录时忽略异常，currentUserId保持为null
        }
        InformationDetailResponse response = contentApplicationService.getInformationDetail(contentId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取信息详情成功", response));
    }

    @PostMapping("/contents/{contentId}/favorites")
    public ResponseEntity<ApiResponse<FavoriteResponse>> addFavorite(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        FavoriteResponse response = contentApplicationService.addFavorite(currentUserId, contentId);
        return ResponseEntity.ok(ApiResponse.success("收藏成功", response));
    }

    @DeleteMapping("/contents/{contentId}/favorites")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        contentApplicationService.removeFavorite(currentUserId, contentId);
        return ResponseEntity.ok(ApiResponse.success("取消收藏成功", null));
    }

    @DeleteMapping("/contents/demands/{contentId}")
    public ResponseEntity<ApiResponse<Void>> deleteDemand(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        contentApplicationService.deleteDemand(currentUserId, contentId);
        return ResponseEntity.ok(ApiResponse.success("删除成功", null));
    }

    @DeleteMapping("/contents/information/{contentId}")
    public ResponseEntity<ApiResponse<Void>> deleteInformation(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        contentApplicationService.deleteInformation(currentUserId, contentId);
        return ResponseEntity.ok(ApiResponse.success("删除成功", null));
    }

    @PostMapping("/contents/information/{contentId}/like")
    public ResponseEntity<ApiResponse<LikeResponse>> likeInformation(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        LikeResponse response = contentApplicationService.likeInformation(currentUserId, contentId);
        return ResponseEntity.ok(ApiResponse.success("点赞成功", response));
    }

    @DeleteMapping("/contents/information/{contentId}/like")
    public ResponseEntity<ApiResponse<LikeResponse>> unlikeInformation(
        @PathVariable Long contentId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        LikeResponse response = contentApplicationService.unlikeInformation(currentUserId, contentId);
        return ResponseEntity.ok(ApiResponse.success("取消点赞成功", response));
    }

    @GetMapping("/users/favorites")
    public ResponseEntity<ApiResponse<FavoritePageResponse>> listFavorites(
        @RequestParam(name = "contentType", required = false) String contentType,
        @RequestParam(name = "sortBy", required = false) String sortBy,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        FavoriteListQuery query = new FavoriteListQuery();
        query.setContentType(contentType);
        query.setSortBy(sortBy);
        if (page != null) {
            query.setPage(page);
        }
        if (pageSize != null) {
            query.setPageSize(pageSize);
        }
        FavoritePageResponse response = contentApplicationService.listFavorites(currentUserId, query);
        return ResponseEntity.ok(ApiResponse.success("获取收藏列表成功", response));
    }

    @GetMapping("/users/{userId}/favorites")
    public ResponseEntity<ApiResponse<FavoritePageResponse>> listUserFavorites(
        @PathVariable Long userId,
        @RequestParam(name = "contentType", required = false) String contentType,
        @RequestParam(name = "sortBy", required = false) String sortBy,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        // 验证授权（需要登录才能查看）
        requireCurrentUserId(authorizationHeader);
        FavoriteListQuery query = new FavoriteListQuery();
        query.setContentType(contentType);
        query.setSortBy(sortBy);
        if (page != null) {
            query.setPage(page);
        }
        if (pageSize != null) {
            query.setPageSize(pageSize);
        }
        FavoritePageResponse response = contentApplicationService.listUserFavorites(userId, query);
        return ResponseEntity.ok(ApiResponse.success("获取用户收藏列表成功", response));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }

    private Long resolveCurrentUserId(String authorizationHeader) {
        try {
            return authContextService.resolve(authorizationHeader).getUserId();
        } catch (Exception e) {
            return null;
        }
    }
}
