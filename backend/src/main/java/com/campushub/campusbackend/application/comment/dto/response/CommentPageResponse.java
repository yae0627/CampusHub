package com.campushub.campusbackend.application.comment.dto.response;

import java.util.List;

/**
 * 评论分页响应。
 */
public class CommentPageResponse {
    private List<CommentListItemResponse> items;
    private long total;
    private int page;
    private int pageSize;

    public List<CommentListItemResponse> getItems() {
        return items;
    }

    public void setItems(List<CommentListItemResponse> items) {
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

