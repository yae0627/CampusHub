package com.campushub.campusbackend.application.content.dto.request;

/**
 * 资讯列表查询条件。
 */
public class InformationListQuery {
    private String tag;
    private String sortBy;
    private int page = 1;
    private int pageSize = 10;

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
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

