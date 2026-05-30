package com.campushub.campusbackend.domain.review.repository;

import com.campushub.campusbackend.domain.review.model.Review;
import com.campushub.campusbackend.domain.review.enums.ReviewStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Review 仓储接口，定义评价的持久化契约。
 */
public interface ReviewRepository {

    /**
     * 按 ID 查询评价。
     *
     * @param reviewId 评价 ID
     * @return 评价对象，如果不存在则返回空
     */
    Optional<Review> findById(Long reviewId);

    /**
     * 按订单 ID 查询所有评价（包括已删除的）。
     *
     * @param orderId 订单 ID
     * @return 评价列表
     */
    List<Review> findByOrderId(Long orderId);

    /**
     * 按订单 ID 查询所有有效评价（仅 ACTIVE 状态）。
     *
     * @param orderId 订单 ID
     * @return 有效评价列表
     */
    List<Review> findActiveByOrderId(Long orderId);

    /**
     * 检查是否存在指定的评价（by orderId, fromUserId, toUserId）。
     * 防止重复提交评价。
     *
     * @param orderId 订单 ID
     * @param fromUserId 评价者 ID
     * @param toUserId 被评价者 ID
     * @return true 如果存在，否则 false
     */
    boolean existsByOrderIdAndFromUserIdAndToUserId(Long orderId, Long fromUserId, Long toUserId);

    /**
     * 按用户 ID 分页查询其作为评价者的评价。
     *
     * @param fromUserId 评价者 ID
     * @param pageable 分页参数
     * @return 分页结果
     */
    Page<Review> findByFromUserId(Long fromUserId, Pageable pageable);

    /**
     * 按用户 ID 分页查询其作为被评价者的评价。
     *
     * @param toUserId 被评价者 ID
     * @param pageable 分页参数
     * @return 分页结果
     */
    Page<Review> findByToUserId(Long toUserId, Pageable pageable);

    /**
     * 按用户 ID 统计其作为被评价者的评价数（仅 ACTIVE 状态）。
     *
     * @param toUserId 被评价者 ID
     * @return 评价总数
     */
    long countByToUserIdAndStatus(Long toUserId, ReviewStatus status);

    /**
     * 保存评价记录。
     *
     * @param review 评价对象
     * @return 保存后的评价对象（包含自动生成的 ID）
     */
    void save(Review review);

    /**
     * 按 ID 删除评价（物理删除）。
     *
     * @param reviewId 评价 ID
     */
    void deleteById(Long reviewId);

    /**
     * 原子更新评价的评分和评论（支持乐观锁）。
     * 仅当版本匹配时才更新，否则返回 0。
     *
     * @param reviewId 评价 ID
     * @param newRating 新评分
     * @param newComment 新评论
     * @param expectedVersion 期望的版本号
     * @return 更新行数（0 表示版本冲突或状态不符）
     */
    int updateReviewRatingAndCommentWithVersion(Long reviewId, BigDecimal newRating, 
                                                String newComment, Long expectedVersion);

    /**
     * 原子更新评价状态为 DELETED（支持乐观锁）。
     * 仅当版本匹配且当前状态为 ACTIVE 时才更新，否则返回 0。
     *
     * @param reviewId 评价 ID
     * @param expectedVersion 期望的版本号
     * @return 更新行数（0 表示版本冲突或状态不符）
     */
    int deleteReviewWithVersion(Long reviewId, Long expectedVersion);

    /**
     * 检查评价是否存在。
     *
     * @param reviewId 评价 ID
     * @return true 如果存在，否则 false
     */
    boolean existsById(Long reviewId);
}
