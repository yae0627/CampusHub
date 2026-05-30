package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.InformationTag;
import java.util.ArrayList;
import java.util.List;

/**
 * 资讯内容领域实体。
 */
public class InformationContent extends Content {
    private Long likeCount;
    private List<InformationTag> informationTags = new ArrayList<>();

    /**
     * 创建资讯内容实例，初始点赞数为0。评论数由父类初始化。
     */
    public InformationContent() {
        super(ContentType.INFORMATION);
        this.likeCount = 0L;
    }

    /**
     * 点赞数加一。
     */
    public void incrementLikeCount() {
        this.likeCount = (likeCount == null ? 0L : likeCount) + 1;
    }

    /**
     * 点赞数减一，最低为0。
     */
    public void decrementLikeCount() {
        long current = likeCount == null ? 0L : likeCount;
        this.likeCount = Math.max(0L, current - 1);
    }



    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount == null ? 0L : likeCount;
    }

    public List<InformationTag> getInformationTags() {
        return informationTags;
    }

    public void setInformationTags(List<InformationTag> informationTags) {
        this.informationTags = informationTags == null ? new ArrayList<>() : new ArrayList<>(informationTags);
    }
}

