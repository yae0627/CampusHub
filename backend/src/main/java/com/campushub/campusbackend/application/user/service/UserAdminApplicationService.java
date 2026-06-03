package com.campushub.campusbackend.application.user.service;

import com.campushub.campusbackend.application.user.dto.request.AdminUserListQuery;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserStatusRequest;
import com.campushub.campusbackend.application.user.dto.response.AdminUserDetailResponse;
import com.campushub.campusbackend.application.user.dto.response.AdminUserPageResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserStatusResponse;

/**
 * 用户管理应用服务接口。
 */
public interface UserAdminApplicationService {

    /**
     * 分页查询用户列表（管理员视角）。
     *
     * @param query 查询条件
     * @param adminId 管理员ID
     * @return 用户分页数据
     */
    AdminUserPageResponse listUsers(AdminUserListQuery query, Long adminId);

    /**
     * 查询用户详情（管理员视角）。
     *
     * @param userId  目标用户ID
     * @param adminId 管理员ID
     * @return 用户详情
     */
    AdminUserDetailResponse getUserDetail(Long userId, Long adminId);

    /**
     * 修改用户状态。
     *
     * @param userId 目标用户ID
     * @param request 状态修改请求
     * @param adminId 操作管理员ID
     * @return 状态修改结果
     */
    UpdateUserStatusResponse updateUserStatus(Long userId, UpdateUserStatusRequest request, Long adminId);
}
