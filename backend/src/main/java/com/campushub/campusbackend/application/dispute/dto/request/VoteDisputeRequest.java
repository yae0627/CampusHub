package com.campushub.campusbackend.application.dispute.dto.request;

/**
 * 纠纷投票请求 DTO。
 */
public class VoteDisputeRequest {

    private String type;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
