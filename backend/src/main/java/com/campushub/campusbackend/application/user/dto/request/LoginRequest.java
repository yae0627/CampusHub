package com.campushub.campusbackend.application.user.dto.request;

/**
 * 用户登录请求参数。
 */
public class LoginRequest {
    private String studentId;
    private String password;

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
