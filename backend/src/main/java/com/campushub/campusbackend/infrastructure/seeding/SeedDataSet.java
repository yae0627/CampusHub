package com.campushub.campusbackend.infrastructure.seeding;

/**
 * 种子数据集，记录所有预置实体的 ID。
 * <p>
 * 由 {@link DatabaseSeeder} 填充，用于前后端联调时提供真实场景的初始数据。
 */
public class SeedDataSet {

    // === 用户 ===
    /** 高级用户：Identity.PREMIUM + CreditLevel.HIGH（95分）+ NORMAL */
    public Long premiumUserId;
    /** 普通用户 A：Identity.NORMAL + CreditLevel.MEDIUM（80分）+ NORMAL */
    public Long normalUserIdA;
    /** 普通用户 B：Identity.NORMAL + CreditLevel.MEDIUM（75分）+ NORMAL */
    public Long normalUserIdB;
    /** 受限用户：Identity.POOR + CreditLevel.LOW（45分）+ LOCKED */
    public Long poorUserId;
    /** 管理员：Identity.ADMIN + CreditLevel.MEDIUM（80分）+ NORMAL */
    public Long adminUserId;

}
