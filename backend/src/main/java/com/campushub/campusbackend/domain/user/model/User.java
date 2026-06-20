package com.campushub.campusbackend.domain.user.model;

import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 用户领域实体。
 * <p>
 * 该实体负责维护用户基础属性和与账户生命周期直接相关的领域行为，
 * 如资料更新、密码变更、状态切换与权限判断。
 */
public class User {
    private Long userId;
    private String passwordHash;
    private String nickname;
    private Campus campus;
    private String studentId;
    private String email;
    private String avatarUrl;
    private LocalDateTime registrationDate;
    private LocalDateTime lastLoginDate;
    private LocalDateTime updatedDate;
    private Identity identity;
    private UserStatus status;
    private UserStatus pendingStatus;

    /**
     * 创建默认用户实例。
     * <p>
     * 默认身份为 {@link Identity#NORMAL}，默认状态为 {@link UserStatus#NORMAL}。
     */
    public User() {
        this.identity = Identity.NORMAL;
        this.status = UserStatus.NORMAL;
        this.registrationDate = LocalDateTime.now();
        this.updatedDate = LocalDateTime.now();
    }

    /**
     * 创建完整用户实例。
     *
     * @param userId 用户ID
     * @param passwordHash 密码哈希
     * @param nickname 昵称
     * @param campus 校区
     * @param studentId 学号
     * @param email 邮箱
     * @param avatarUrl 头像URL
     * @param registrationDate 注册时间，为空时使用当前时间
     * @param lastLoginDate 上次登录时间
     * @param updatedDate 更新时间，为空时使用当前时间
     * @param identity 身份，为空时默认普通用户
     * @param status 状态，为空时默认正常状态
     */
    public User(Long userId, String passwordHash, String nickname, Campus campus, String studentId, String email, String avatarUrl,
                LocalDateTime registrationDate, LocalDateTime lastLoginDate, LocalDateTime updatedDate,
                Identity identity, UserStatus status) {
        this.userId = userId;
        this.passwordHash = requireNonBlank(passwordHash, "passwordHash");
        this.nickname = requireNonBlank(nickname, "nickname");
        this.campus = Objects.requireNonNull(campus, "campus cannot be null");
        this.studentId = requireNonBlank(studentId, "studentId");
        this.email = email;
        this.avatarUrl = avatarUrl;
        this.registrationDate = registrationDate == null ? LocalDateTime.now() : registrationDate;
        this.lastLoginDate = lastLoginDate;
        this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
        this.identity = identity == null ? Identity.NORMAL : identity;
        this.status = status == null ? UserStatus.NORMAL : status;
    }

    /**
     * 更新用户资料。
     *
     * @param nickname 新昵称，可为空；为空或空白时保持不变
     * @param campus 新校区，可为空；为空时保持不变
     * @param email 新邮箱，可为空
     */
    public void updateProfile(String nickname, Campus campus, String email) {
        if (nickname != null && !nickname.isBlank()) {
            this.nickname = nickname;
        }
        if (campus != null) {
            this.campus = campus;
        }
        this.email = email;
        touchUpdatedDate();
    }

    /**
     * 修改密码哈希。
     *
     * @param newPasswordHash 新密码哈希，不能为空
     */
    public void changePassword(String newPasswordHash) {
        this.passwordHash = requireNonBlank(newPasswordHash, "newPasswordHash");
        touchUpdatedDate();
    }

    /**
     * 记录登录时间。
     *
     * @param loginTime 登录时间，为空时使用当前时间
     */
    public void recordLogin(LocalDateTime loginTime) {
        this.lastLoginDate = loginTime == null ? LocalDateTime.now() : loginTime;
        touchUpdatedDate();
    }

    /**
     * 注销账户，将状态置为 {@link UserStatus#DEACTIVATED}。
     */
    public void deactivateAccount() {
        this.status = UserStatus.DEACTIVATED;
        touchUpdatedDate();
    }

    /**
     * 变更用户身份。
     *
     * @param newIdentity 新身份，不能为空
     */
    public void changeIdentity(Identity newIdentity) {
        this.identity = Objects.requireNonNull(newIdentity, "newIdentity cannot be null");
        touchUpdatedDate();
    }

    /**
     * 变更用户状态。
     *
     * @param newStatus 新状态，不能为空
     */
    public void changeStatus(UserStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus, "newStatus cannot be null");
        touchUpdatedDate();
    }

    /**
     * 判断当前用户是否允许登录。
     *
     * @return true 表示允许登录
     */
    public boolean canLogin() {
        return this.status == UserStatus.NORMAL || this.status == UserStatus.LOCKED;
    }

    /**
     * 判断当前用户是否允许发布内容。
     *
     * @return true 表示允许发布
     */
    public boolean canPublishContent() {
        return this.status == UserStatus.NORMAL;
    }

    /**
     * 判断当前用户是否允许接单。
     *
     * @return true 表示允许接单
     */
    public boolean canAcceptOrder() {
        return this.status == UserStatus.NORMAL;
    }

    /**
     * 判断当前用户是否允许评论。
     *
     * @return true 表示允许评论
     */
    public boolean canComment() {
        return this.status == UserStatus.NORMAL;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = requireNonBlank(passwordHash, "passwordHash");
        touchUpdatedDate();
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = requireNonBlank(nickname, "nickname");
        touchUpdatedDate();
    }

    public Campus getCampus() {
        return campus;
    }

    public void setCampus(Campus campus) {
        this.campus = Objects.requireNonNull(campus, "campus cannot be null");
        touchUpdatedDate();
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = requireNonBlank(studentId, "studentId");
        touchUpdatedDate();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        touchUpdatedDate();
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
        touchUpdatedDate();
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate == null ? LocalDateTime.now() : registrationDate;
        touchUpdatedDate();
    }

    public LocalDateTime getLastLoginDate() {
        return lastLoginDate;
    }

    public void setLastLoginDate(LocalDateTime lastLoginDate) {
        this.lastLoginDate = lastLoginDate;
        touchUpdatedDate();
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
    }

    public Identity getIdentity() {
        return identity;
    }

    public void setIdentity(Identity identity) {
        this.identity = Objects.requireNonNull(identity, "identity cannot be null");
        touchUpdatedDate();
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = Objects.requireNonNull(status, "status cannot be null");
        touchUpdatedDate();
    }

    public UserStatus getPendingStatus() {
        return pendingStatus;
    }

    public void setPendingStatus(UserStatus pendingStatus) {
        this.pendingStatus = pendingStatus;
    }

    private void touchUpdatedDate() {
        this.updatedDate = LocalDateTime.now();
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value;
    }
}
