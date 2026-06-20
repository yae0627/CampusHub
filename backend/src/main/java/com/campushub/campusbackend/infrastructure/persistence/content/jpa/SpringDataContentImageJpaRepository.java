package com.campushub.campusbackend.infrastructure.persistence.content.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 内容图片关联仓储。
 */
public interface SpringDataContentImageJpaRepository extends JpaRepository<ContentImageJpaEntity, Long> {

    /**
     * 根据内容 ID 查询所有关联图片，按显示顺序升序排列。
     *
     * @param contentId 内容 ID
     * @return 图片关联列表
     */
    List<ContentImageJpaEntity> findByContentIdOrderByDisplayOrderAsc(Long contentId);

    /**
     * 根据内容 ID 删除所有关联图片记录。
     *
     * @param contentId 内容 ID
     */
    void deleteByContentId(Long contentId);

    List<ContentImageJpaEntity> findByContentIdInOrderByDisplayOrderAsc(List<Long> contentIds);
}

