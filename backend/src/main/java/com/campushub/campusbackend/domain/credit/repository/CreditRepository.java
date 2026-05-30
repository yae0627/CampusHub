package com.campushub.campusbackend.domain.credit.repository;

import com.campushub.campusbackend.domain.credit.model.Credit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 信用仓储接口。
 */
@SuppressWarnings("unused")
public interface CreditRepository {

    /**
     * 按用户ID查询信用信息。
     *
     * @param userId 用户ID
     * @return 信用信息（存在时）
     */
    Optional<Credit> findByUserId(Long userId);

    /**
     * 批量按用户ID查询信用信息。
     * <p>
     * 用于防止 N+1 查询问题。返回结果为 Map，key 为 userId，value 为对应的 Credit 对象。
     * 若某用户不存在信用记录，则不包含在 Map 中。
     *
     * @param userIds 用户ID列表
     * @return 用户ID到信用信息的映射
     */
    Map<Long, Credit> findByUserIds(List<Long> userIds);

    /**
     * 检查用户是否存在信用记录。
     *
     * @param userId 用户ID
     * @return true 表示存在
     */
    boolean existsByUserId(Long userId);

    /**
     * 保存或更新信用信息。
     *
     * @param credit 信用对象
     * @return 保存后的信用对象
     */
    void save(Credit credit);
}
