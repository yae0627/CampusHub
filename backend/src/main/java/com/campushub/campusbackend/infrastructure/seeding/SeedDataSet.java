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

    // === 资讯 ===
    /** PremiumUser 发布的校园活动通知 */
    public Long infoCampusEventId;
    /** NormalUserA 发布的二手教材转让 */
    public Long infoTextbookId;
    /** AdminUser 发布的网络维护通知 */
    public Long infoNetworkMaintenanceId;

    // === 评论 ===
    /** NormalUserB 对 infoCampusEvent 的顶级评论 */
    public Long commentOnEventId;
    /** PremiumUser 对 commentOnEvent 的回复 */
    public Long replyToEventId;
    /** NormalUserA 对 infoCampusEvent 的另一条顶级评论 */
    public Long commentVolunteerId;
    /** PremiumUser 对 infoTextbook 的顶级评论 */
    public Long commentOnTextbookId;
}
