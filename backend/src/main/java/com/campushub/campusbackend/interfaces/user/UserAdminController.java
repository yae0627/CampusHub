package com.campushub.campusbackend.interfaces.user;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.user.dto.request.AdminUserListQuery;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserStatusRequest;
import com.campushub.campusbackend.application.user.dto.response.AdminUserDetailResponse;
import com.campushub.campusbackend.application.user.dto.response.AdminUserPageResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserStatusResponse;
import com.campushub.campusbackend.application.user.service.UserAdminApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口。
 */
@RestController
@RequestMapping("/api/admin/users")
public class UserAdminController {
    private final UserAdminApplicationService userAdminApplicationService;
    private final AuthContextService authContextService;

    public UserAdminController(
        UserAdminApplicationService userAdminApplicationService,
        AuthContextService authContextService
    ) {
        this.userAdminApplicationService = userAdminApplicationService;
        this.authContextService = authContextService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AdminUserPageResponse>> listUsers(
        AdminUserListQuery query,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        AdminUserPageResponse response = userAdminApplicationService.listUsers(query, adminId);
        return ResponseEntity.ok(ApiResponse.success("获取用户列表成功", response));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<AdminUserDetailResponse>> getUserDetail(
        @PathVariable Long userId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        AdminUserDetailResponse response = userAdminApplicationService.getUserDetail(userId, adminId);
        return ResponseEntity.ok(ApiResponse.success("获取用户详情成功", response));
    }

    @PatchMapping("/{userId}/status")
    public ResponseEntity<ApiResponse<UpdateUserStatusResponse>> updateUserStatus(
        @PathVariable Long userId,
        @RequestBody UpdateUserStatusRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        UpdateUserStatusResponse response = userAdminApplicationService.updateUserStatus(userId, request, adminId);
        return ResponseEntity.ok(ApiResponse.success("用户状态已更新", response));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}

