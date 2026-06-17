package com.campushub.campusbackend.application.user.service;

import com.campushub.campusbackend.application.user.dto.request.UpdateUserAvatarRequest;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserPasswordRequest;
import com.campushub.campusbackend.application.user.dto.request.UpdateUserProfileRequest;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserAvatarResponse;
import com.campushub.campusbackend.application.user.dto.response.UpdateUserProfileResponse;
import com.campushub.campusbackend.application.user.dto.response.UserProfileResponse;
import com.campushub.campusbackend.application.user.dto.response.UserSearchResponse;

import java.util.List;

/**
 * 用户应用服务接口。
 */
public interface UserApplicationService {

    /**
     * 获取当前登录用户资料。
     *
     * @param currentUserId 当前用户ID
     * @return 用户资料
     */
    UserProfileResponse getCurrentUserProfile(Long currentUserId);

    /**
     * 获取指定用户资料。
     *
     * @param currentUserId 当前用户ID
     * @param userId 目标用户ID
     * @return 用户资料
     */
    UserProfileResponse getUserProfile(Long currentUserId, Long userId);

    /**
     * 更新用户资料。
     *
     * @param currentUserId 当前用户ID
     * @param userId 目标用户ID
     * @param request 更新请求
     * @return 更新结果
     */
    UpdateUserProfileResponse updateUserProfile(Long currentUserId, Long userId, UpdateUserProfileRequest request);

    /**
     * 更新用户头像。
     *
     * @param currentUserId 当前用户ID
     * @param userId 目标用户ID
     * @param request 头像更新请求
     * @return 更新结果
     */
    UpdateUserAvatarResponse updateUserAvatar(Long currentUserId, Long userId, UpdateUserAvatarRequest request);

    /**
     * 修改密码。
     *
     * @param currentUserId 当前用户ID
     * @param userId 目标用户ID
     * @param request 密码变更请求
     */
    void updateUserPassword(Long currentUserId, Long userId, UpdateUserPasswordRequest request);

    /**
     * 注销账户。
     *
     * @param currentUserId 当前用户ID
     * @param userId 目标用户ID
     */
    void deleteUserAccount(Long currentUserId, Long userId);

    /**
     * 按昵称或学号搜索用户（排除当前用户）。
     *
     * @param currentUserId 当前用户ID
     * @param keyword 搜索关键词
     * @return 匹配用户列表
     */
    List<UserSearchResponse> searchUsers(Long currentUserId, String keyword);
}
