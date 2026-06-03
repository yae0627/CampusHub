package com.campushub.campusbackend.application.dispute.dto.response;

/**
 * 纠纷投票响应 DTO。
 */
public class VoteDisputeResponse {

    private Long disputeId;
    private int supportCount;
    private int opposeCount;
    private String myVote;

    public Long getDisputeId() {
        return disputeId;
    }

    public void setDisputeId(Long disputeId) {
        this.disputeId = disputeId;
    }

    public int getSupportCount() {
        return supportCount;
    }

    public void setSupportCount(int supportCount) {
        this.supportCount = supportCount;
    }

    public int getOpposeCount() {
        return opposeCount;
    }

    public void setOpposeCount(int opposeCount) {
        this.opposeCount = opposeCount;
    }

    public String getMyVote() {
        return myVote;
    }

    public void setMyVote(String myVote) {
        this.myVote = myVote;
    }
}
