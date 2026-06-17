package com.campushub.campusbackend.application.user.dto.response;

import java.util.List;

/**
 * 管理端用户分页响应。
 */
public class AdminUserPageResponse {
    private List<AdminUserListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<AdminUserListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<AdminUserListItemResponse> items) {
        this.items = items;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}

