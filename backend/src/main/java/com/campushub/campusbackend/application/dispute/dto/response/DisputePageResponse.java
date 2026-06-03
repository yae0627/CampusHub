package com.campushub.campusbackend.application.dispute.dto.response;

import java.util.List;

/**
 * 纠纷分页响应 DTO。
 */
public class DisputePageResponse {

    private List<DisputeListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<DisputeListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<DisputeListItemResponse> items) {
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
