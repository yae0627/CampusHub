package com.campushub.campusbackend.application.content.dto.response;

import java.util.List;

/**
 * 收藏分页响应。
 */
public class FavoritePageResponse {
    private List<FavoriteListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<FavoriteListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<FavoriteListItemResponse> items) {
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

