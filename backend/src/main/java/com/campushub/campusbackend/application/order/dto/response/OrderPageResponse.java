package com.campushub.campusbackend.application.order.dto.response;

import java.util.List;

/**
 * 订单分页响应。
 */
public class OrderPageResponse {
    private List<OrderListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<OrderListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<OrderListItemResponse> items) {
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
