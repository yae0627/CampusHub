package com.campushub.campusbackend.infrastructure.seeding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 种子数据启动器。
 * <p>
 * 仅在 {@code seed} profile 激活时执行（前后端联调场景）。
 * 通过 {@link DatabaseSeeder} 写入预置用户和内容数据。
 *
 * <pre>
 * # 启动命令
 * mvn spring-boot:run -Dspring-boot.run.profiles=seed
 * </pre>
 */
@Component
@Profile("seed")
public class SeedDataRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataRunner.class);

    private final DatabaseSeeder seeder;

    public SeedDataRunner(DatabaseSeeder seeder) {
        this.seeder = seeder;
    }

    @Override
    public void run(String... args) {
        log.info("=== 开始写入种子数据（profile=seed） ===");

        SeedDataSet data = seeder.seedUsers();
        seeder.seedContent(data);

        log.info("=== 种子数据写入完成 ===");
        log.info("");
        log.info("可使用的测试账户：");
        log.info("  PREMIUM  : 学号=202600201  密码=Pass123!  信用=95/HIGH  状态=正常");
        log.info("  NORMAL A : 学号=202600202  密码=Pass123!  信用=80/MEDIUM  状态=正常");
        log.info("  NORMAL B : 学号=202600203  密码=Pass123!  信用=75/MEDIUM  状态=正常");
        log.info("  POOR     : 学号=202600204  密码=Pass123!  信用=45/LOW  状态=LOCKED（可登录但受限）");
        log.info("  ADMIN    : 学号=202600205  密码=Pass123!  信用=80/MEDIUM  状态=正常");
        log.info("");
        log.info("预置资讯（供前端联调使用）：");
        log.info("  校园文化节活动通知 (id={}) — PremiumUser 发布，2条顶级评论+1条回复", data.infoCampusEventId);
        log.info("  二手教材转让 (id={}) — NormalUserA 发布，1条评论", data.infoTextbookId);
        log.info("  网络维护通知 (id={}) — AdminUser 发布，无评论", data.infoNetworkMaintenanceId);
    }
}
