package com.campushub.campusbackend.domain.credit.model;

import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 信用变动记录实体。
 * <p>
 * 该实体负责记录每一次信用分的变动，包括变动值、原因、相关ID等信息，
 * 用于审计和追踪用户信用分的变化历史。
 */
public class CreditRecord {
	private Long recordId;
	private Long userId;
	private Double delta;
	private CreditChangeType reason;
	private Long relatedId;
	private LocalDateTime createdDate;

	/**
	 * 创建默认信用变动记录实例。
	 */
	public CreditRecord() {
		this.createdDate = LocalDateTime.now();
	}

	/**
	 * 创建完整信用变动记录实例。
	 *
	 * @param recordId 记录唯一标识
	 * @param userId 用户ID，不能为空
	 * @param delta 信用分变动值（正数或负数），不能为空
	 * @param reason 变动原因，不能为空
	 * @param relatedId 相关ID（Order, Review, Dispute），可为空
	 * @param createdDate 创建日期，为空时使用当前时间
	 */
	public CreditRecord(Long recordId, Long userId, Double delta, CreditChangeType reason,
					   Long relatedId, LocalDateTime createdDate) {
		this.recordId = recordId;
		this.userId = Objects.requireNonNull(userId, "userId cannot be null");
		this.delta = Objects.requireNonNull(delta, "delta cannot be null");
		this.reason = Objects.requireNonNull(reason, "reason cannot be null");
		this.relatedId = relatedId;
		this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
	}

	/**
	 * 创建信用变动记录。
	 * <p>
	 * 静态工厂方法，用于创建新的信用变动记录实例。
	 *
	 * @param userId 用户ID，不能为空
	 * @param delta 信用分变动值（正数或负数），不能为空
	 * @param reason 变动原因，不能为空
	 * @param relatedId 相关ID（Order, Review, Dispute），可为空
	 * @return 新创建的信用变动记录实例
	 */
	public static CreditRecord createRecord(Long userId, Double delta, CreditChangeType reason, Long relatedId) {
		return new CreditRecord(null, userId, delta, reason, relatedId, LocalDateTime.now());
	}

	// Getters and Setters

	public Long getRecordId() {
		return recordId;
	}

	public void setRecordId(Long recordId) {
		this.recordId = recordId;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = Objects.requireNonNull(userId, "userId cannot be null");
	}

	public Double getDelta() {
		return delta;
	}

	public void setDelta(Double delta) {
		this.delta = Objects.requireNonNull(delta, "delta cannot be null");
	}

	public CreditChangeType getReason() {
		return reason;
	}

	public void setReason(CreditChangeType reason) {
		this.reason = Objects.requireNonNull(reason, "reason cannot be null");
	}

	public Long getRelatedId() {
		return relatedId;
	}

	public void setRelatedId(Long relatedId) {
		this.relatedId = relatedId;
	}

	public LocalDateTime getCreatedDate() {
		return createdDate;
	}

	public void setCreatedDate(LocalDateTime createdDate) {
		this.createdDate = createdDate == null ? LocalDateTime.now() : createdDate;
	}
}
