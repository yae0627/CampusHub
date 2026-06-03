package com.campushub.campusbackend.application.content.dto.response;

import java.util.List;

/**
 * 资讯分页响应。
 */
public class InformationPageResponse {
    private List<InformationListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<InformationListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<InformationListItemResponse> items) {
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

