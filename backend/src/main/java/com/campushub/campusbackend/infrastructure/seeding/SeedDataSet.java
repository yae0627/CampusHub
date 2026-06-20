package com.campushub.campusbackend.infrastructure.seeding;

import java.util.ArrayList;
import java.util.List;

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

    // === 内容 ===
    /** 种子资讯 ID 列表 */
    public List<Long> informationIds = new ArrayList<>();
    /** 种子需求 ID 列表 */
    public List<Long> demandIds = new ArrayList<>();
    /** 种子订单 ID 列表 */
    public List<Long> orderIds = new ArrayList<>();
    /** 种子纠纷 ID 列表 */
    public List<Long> disputeIds = new ArrayList<>();
    /** 种子图片 ID 列表 */
    public List<Long> imageIds = new ArrayList<>();

}
