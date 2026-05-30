package com.campushub.campusbackend.application.user.dto.request;

import com.campushub.campusbackend.domain.user.enums.UserStatus;

/**
 * 管理端用户列表查询参数。
 */
public class AdminUserListQuery {
    private String keyword;
    private UserStatus status;
    private Integer page = 1;
    private Integer pageSize = 20;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}

