package com.campushub.campusbackend.domain.credit.model;

import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 信用域实体。
 * <p>
 * 该实体负责维护用户的信用分数、等级、违规次数等信息，
 * 以及相关的业务方法如增加/减少信用分和更新信用等级。
 */
public class Credit {
	private Long creditId;
	private Long userId;
	private Double creditScore;
	private CreditLevel level;
	private Integer violationCount;
	private LocalDateTime updatedDate;

	/**
	 * 创建默认信用实例。
	 * <p>
	 * 默认信用分为 75.0，等级为 {@link CreditLevel#MEDIUM}，违规次数为 0。
	 */
	public Credit() {
		this.creditScore = 75.0;
		this.level = CreditLevel.MEDIUM;
		this.violationCount = 0;
		this.updatedDate = LocalDateTime.now();
	}

	/**
	 * 创建完整信用实例。
	 *
	 * @param creditId 信用记录ID
	 * @param userId 用户ID，不能为空
	 * @param creditScore 信用分数，不能为空
	 * @param level 信用等级，为空时默认 {@link CreditLevel#MEDIUM}
	 * @param violationCount 违规次数，不能为空
	 * @param updatedDate 更新时间，为空时使用当前时间
	 */
	public Credit(Long creditId, Long userId, Double creditScore, CreditLevel level, 
				  Integer violationCount, LocalDateTime updatedDate) {
		this.creditId = creditId;
		this.userId = Objects.requireNonNull(userId, "userId cannot be null");
		this.creditScore = Objects.requireNonNull(creditScore, "creditScore cannot be null");
		this.level = level == null ? CreditLevel.MEDIUM : level;
		this.violationCount = Objects.requireNonNull(violationCount, "violationCount cannot be null");
		this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
	}

	/**
	 * 增加信用分。
	 * <p>
	 * 增加指定数量的信用分，并更新信用等级。
	 *
	 * @param points 增加的分数，必须为正数
	 */
	public void increaseCredit(Double points) {
		if (points == null || points <= 0) {
			throw new IllegalArgumentException("points must be a positive number");
		}
		this.creditScore += points;
		// 信用分上限为 100.0，保留一位小数
		this.creditScore = Math.min(this.creditScore, 100.0);
		this.creditScore = Math.round(this.creditScore * 10.0) / 10.0;
		updateCreditLevel();
		touchUpdatedDate();
	}

	/**
	 * 减少信用分。
	 * <p>
	 * 减少指定数量的信用分，并更新信用等级。
	 *
	 * @param points 减少的分数，必须为正数
	 */
	public void decreaseCredit(Double points) {
		if (points == null || points <= 0) {
			throw new IllegalArgumentException("points must be a positive number");
		}
		this.creditScore -= points;
		// 信用分下限为 0.0，保留一位小数
		this.creditScore = Math.max(this.creditScore, 0.0);
		this.creditScore = Math.round(this.creditScore * 10.0) / 10.0;
		updateCreditLevel();
		touchUpdatedDate();
	}

	/**
	 * 记录一次违规行为。
	 * <p>
	 */
	public void recordViolation() {
		this.violationCount++;
		touchUpdatedDate();
	}

	/**
	 * 根据当前信用分数和违规次数更新信用等级。
	 * <p>
	 * 等级规则：
	 * <ul>
	 *   <li>HIGH：信用分 >= 90</li>
	 *   <li>MEDIUM：信用分 >= 60</li>
	 *   <li>LOW：其他情况</li>
	 * </ul>
	 */
	public void updateCreditLevel() {
		if (this.creditScore >= 90) {
			this.level = CreditLevel.HIGH;
		} else if (this.creditScore >= 60) {
			this.level = CreditLevel.MEDIUM;
		} else {
			this.level = CreditLevel.LOW;
		}
		touchUpdatedDate();
	}

	/**
	 * 更新 updatedDate 为当前时间。
	 */
	private void touchUpdatedDate() {
		this.updatedDate = LocalDateTime.now();
	}

	// Getters and Setters

	public Long getCreditId() {
		return creditId;
	}

	public void setCreditId(Long creditId) {
		this.creditId = creditId;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = Objects.requireNonNull(userId, "userId cannot be null");
		touchUpdatedDate();
	}

	public Double getCreditScore() {
		return creditScore;
	}

	public void setCreditScore(Double creditScore) {
		this.creditScore = Objects.requireNonNull(creditScore, "creditScore cannot be null");
		// 确保分数在有效范围内
		if (this.creditScore < 0.0) {
			this.creditScore = 0.0;
		} else if (this.creditScore > 100.0) {
			this.creditScore = 100.0;
		}
		updateCreditLevel();
		touchUpdatedDate();
	}

	public CreditLevel getLevel() {
		return level;
	}

	public void setLevel(CreditLevel level) {
		this.level = Objects.requireNonNull(level, "level cannot be null");
		touchUpdatedDate();
	}

	public Integer getViolationCount() {
		return violationCount;
	}

	public void setViolationCount(Integer violationCount) {
		this.violationCount = Objects.requireNonNull(violationCount, "violationCount cannot be null");
		if (this.violationCount < 0) {
			this.violationCount = 0;
		}
		updateCreditLevel();
		touchUpdatedDate();
	}

	public LocalDateTime getUpdatedDate() {
		return updatedDate;
	}

	public void setUpdatedDate(LocalDateTime updatedDate) {
		this.updatedDate = updatedDate == null ? LocalDateTime.now() : updatedDate;
	}
}
