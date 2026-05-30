package com.campushub.campusbackend.application.report.dto.response;

import java.util.List;

/**
 * 举报分页响应。
 */
public class ReportPageResponse {
    private List<ReportListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<ReportListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<ReportListItemResponse> items) {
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
