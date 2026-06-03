package com.campushub.campusbackend.application.credit.dto.response;

import java.util.List;

/**
 * 信用变动记录分页响应数据。
 */
public class CreditRecordPageResponse {
    private List<CreditRecordItemResponse> items;
    private Long total;
    private Integer page;
    private Integer pageSize;

    public CreditRecordPageResponse() {
    }

    public CreditRecordPageResponse(List<CreditRecordItemResponse> items, Long total, 
                                   Integer page, Integer pageSize) {
        this.items = items;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
    }

    public List<CreditRecordItemResponse> getItems() {
        return items;
    }

    public void setItems(List<CreditRecordItemResponse> items) {
        this.items = items;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
