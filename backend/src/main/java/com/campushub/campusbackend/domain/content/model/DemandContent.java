package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.user.enums.Campus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 需求内容领域实体。
 */
public class DemandContent extends Content {
    private Campus campus;
    private String location;
    private BigDecimal reward;
    private LocalDateTime deadline;
    private Boolean isNeedAgree;
    private DemandStatus demandStatus;

    /**
     * 创建需求内容实例，初始为开放状态，默认需要同意。
     */
    public DemandContent() {
        super(ContentType.DEMAND);
        this.demandStatus = DemandStatus.OPEN;
        this.isNeedAgree = Boolean.TRUE;
    }

    public Campus getCampus() {
        return campus;
    }

    public void setCampus(Campus campus) {
        this.campus = campus;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = requireNonBlank(location, "location");
    }

    public BigDecimal getReward() {
        return reward;
    }

    public void setReward(BigDecimal reward) {
        this.reward = Objects.requireNonNull(reward, "reward cannot be null");
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public Boolean getIsNeedAgree() {
        return isNeedAgree;
    }

    public void setIsNeedAgree(Boolean isNeedAgree) {
        this.isNeedAgree = isNeedAgree == null ? Boolean.TRUE : isNeedAgree;
    }

    public DemandStatus getDemandStatus() {
        return demandStatus;
    }

    public void setDemandStatus(DemandStatus demandStatus) {
        this.demandStatus = demandStatus == null ? DemandStatus.OPEN : demandStatus;
    }
}

