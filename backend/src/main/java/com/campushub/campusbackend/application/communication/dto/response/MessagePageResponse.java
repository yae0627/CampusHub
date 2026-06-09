package com.campushub.campusbackend.application.communication.dto.response;

import java.util.List;

/**
 * 消息分页响应。
 */
public class MessagePageResponse {

    private List<MessageResponse> items;
    private long total;
    private int pageNum;
    private int pageSize;

    public List<MessageResponse> getItems() {
        return items;
    }

    public void setItems(List<MessageResponse> items) {
        this.items = items;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}
