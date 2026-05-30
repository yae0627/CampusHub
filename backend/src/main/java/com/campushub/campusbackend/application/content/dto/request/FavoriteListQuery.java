package com.campushub.campusbackend.application.content.dto.request;

/**
 * 收藏列表查询条件。
 */
public class FavoriteListQuery {
    private String contentType;
    private String sortBy;
    private int page = 1;
    private int pageSize = 10;

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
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

