package com.campushub.campusbackend.infrastructure.persistence.dispute.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 纠纷图片关联仓储。
 */
public interface SpringDataDisputeImageJpaRepository extends JpaRepository<DisputeImageJpaEntity, Long> {

    /**
     * 根据纠纷 ID 查询所有关联图片，按显示顺序升序排列。
     *
     * @param disputeId 纠纷 ID
     * @return 图片关联列表
     */
    List<DisputeImageJpaEntity> findByDisputeIdOrderByDisplayOrderAsc(Long disputeId);

    /**
     * 根据纠纷 ID 删除所有关联图片记录。
     *
     * @param disputeId 纠纷 ID
     */
    void deleteByDisputeId(Long disputeId);

    List<DisputeImageJpaEntity> findByDisputeIdInOrderByDisplayOrderAsc(List<Long> disputeIds);
}
