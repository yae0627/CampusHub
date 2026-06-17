package com.campushub.campusbackend.application.credit.dto.request;

/**
 * 信用记录查询请求。
 */
public class CreditRecordListQuery {
    private Integer page = 1;
    private Integer pageSize = 10;

    public CreditRecordListQuery() {
    }

    public CreditRecordListQuery(Integer page, Integer pageSize) {
        this.page = page == null || page < 1 ? 1 : page;
        this.pageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page == null || page < 1 ? 1 : page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
    }
}
