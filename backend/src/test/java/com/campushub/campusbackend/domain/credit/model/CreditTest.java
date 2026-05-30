package com.campushub.campusbackend.domain.credit.model;

import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 信用领域模型单元测试。
 * <p>
 * 测试对象：{@link Credit}，用户信用分数管理，包括信用初始化、分数增减、等级评估等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>信用初始化：新用户初始分数、初始等级等字段验证</li>
 *   <li>分数变更：加分（好评、完成订单）、扣分（差评、违约）操作</li>
 *   <li>等级评估：根据分数区间判断用户等级（如Gold、Silver、Bronze）</li>
 *   <li>业务规则：分数上下限、等级变化时的通知、分值变更历史记录</li>
 * </ul>
 */
class CreditTest {

    @Test
    void defaultConstructor_shouldInitializeWithDefaults() {
        Credit credit = new Credit();

        assertEquals(75.0, credit.getCreditScore());
        assertEquals(CreditLevel.MEDIUM, credit.getLevel());
        assertEquals(0, credit.getViolationCount());
        assertNotNull(credit.getUpdatedDate());
    }

    @Test
    void parameterizedConstructor_shouldSetAllFields() {
        Credit credit = new Credit(1L, 100L, 85.0, null, 2, null);

        assertEquals(1L, credit.getCreditId());
        assertEquals(100L, credit.getUserId());
        assertEquals(85.0, credit.getCreditScore());
        assertEquals(CreditLevel.MEDIUM, credit.getLevel());
        assertEquals(2, credit.getViolationCount());
        assertNotNull(credit.getUpdatedDate());
    }

    @Test
    void increaseCredit_shouldIncreaseScore() {
        Credit credit = new Credit();
        credit.increaseCredit(10.0);

        assertEquals(85.0, credit.getCreditScore());
        assertEquals(CreditLevel.MEDIUM, credit.getLevel());
    }

    @Test
    void increaseCredit_shouldCapAt100() {
        Credit credit = new Credit();
        credit.setCreditScore(95.0);
        credit.increaseCredit(10.0);

        assertEquals(100.0, credit.getCreditScore());
    }

    @Test
    void increaseCredit_nullOrNonPositive_shouldThrow() {
        Credit credit = new Credit();
        assertThrows(IllegalArgumentException.class, () -> credit.increaseCredit(null));
        assertThrows(IllegalArgumentException.class, () -> credit.increaseCredit(0.0));
        assertThrows(IllegalArgumentException.class, () -> credit.increaseCredit(-1.0));
    }

    @Test
    void decreaseCredit_shouldDecreaseScore() {
        Credit credit = new Credit();
        credit.decreaseCredit(10.0);

        assertEquals(65.0, credit.getCreditScore());
    }

    @Test
    void decreaseCredit_shouldFloorAt0() {
        Credit credit = new Credit();
        credit.setCreditScore(5.0);
        credit.decreaseCredit(10.0);

        assertEquals(0.0, credit.getCreditScore());
    }

    @Test
    void decreaseCredit_nullOrNonPositive_shouldThrow() {
        Credit credit = new Credit();
        assertThrows(IllegalArgumentException.class, () -> credit.decreaseCredit(null));
        assertThrows(IllegalArgumentException.class, () -> credit.decreaseCredit(0.0));
        assertThrows(IllegalArgumentException.class, () -> credit.decreaseCredit(-1.0));
    }

    @Test
    void recordViolation_shouldIncrementCount() {
        Credit credit = new Credit();
        credit.recordViolation();
        assertEquals(1, credit.getViolationCount());

        credit.recordViolation();
        assertEquals(2, credit.getViolationCount());
    }

    @Test
    void updateCreditLevel_highWhen90OrAbove() {
        Credit credit = new Credit();
        credit.setCreditScore(90.0);
        assertEquals(CreditLevel.HIGH, credit.getLevel());

        credit.setCreditScore(95.0);
        assertEquals(CreditLevel.HIGH, credit.getLevel());
    }

    @Test
    void updateCreditLevel_mediumWhen60OrAbove() {
        Credit credit = new Credit();
        credit.setCreditScore(60.0);
        assertEquals(CreditLevel.MEDIUM, credit.getLevel());

        credit.setCreditScore(75.0);
        assertEquals(CreditLevel.MEDIUM, credit.getLevel());
    }

    @Test
    void updateCreditLevel_lowWhenBelow60() {
        Credit credit = new Credit();
        credit.setCreditScore(59.0);
        assertEquals(CreditLevel.LOW, credit.getLevel());

        credit.setCreditScore(0.0);
        assertEquals(CreditLevel.LOW, credit.getLevel());
    }

    @Test
    void setCreditScore_outOfRange_shouldClamp() {
        Credit credit = new Credit();
        credit.setCreditScore(150.0);
        assertEquals(100.0, credit.getCreditScore());

        credit.setCreditScore(-10.0);
        assertEquals(0.0, credit.getCreditScore());
    }
}
