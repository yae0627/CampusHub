package com.campushub.campusbackend.application.user.dto.request;

/**
 * 用户资料更新请求。
 */
public class UpdateUserProfileRequest {
    private String nickname;
    private String campus;
    private String email;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}

