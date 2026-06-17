package com.campushub.campusbackend.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/**
 * MySQL 集成测试抽象基类。
 * <p>
 * 连接本机 MySQL {@code campushub_test} 数据库，通过 {@code @Sql} 自动建表，
 * 通过 {@code @Transactional} 自动回滚测试数据。
 * <p>
 * 前置条件：本机需运行 MySQL 服务（默认 localhost:3306）。
 * 首次运行会自动创建 {@code campushub_test} 数据库。
 * <p>
 * 使用方式：
 * <pre>
 * &#64;Tag("integration-test")
 * class XxxIntegrationTest extends AbstractIntegrationTest {
 *     &#64;Test
 *     void testSomething() { ... }
 * }
 * </pre>
 */
@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
@Sql(scripts = "/sql/init-schema-it.sql",
     executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
public abstract class AbstractIntegrationTest {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    /**
     * 清空所有表并重置自增计数器。
     * 按外键依赖顺序（子表先删）执行 TRUNCATE，用于非 {@code @Transactional} 场景。
     */
    protected void truncateAllTables() {
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
        jdbcTemplate.execute("TRUNCATE TABLE notifications");
        jdbcTemplate.execute("TRUNCATE TABLE messages");
        jdbcTemplate.execute("TRUNCATE TABLE conversations");
        jdbcTemplate.execute("TRUNCATE TABLE report_images");
        jdbcTemplate.execute("TRUNCATE TABLE reports");
        jdbcTemplate.execute("TRUNCATE TABLE dispute_images");
        jdbcTemplate.execute("TRUNCATE TABLE dispute_votes");
        jdbcTemplate.execute("TRUNCATE TABLE disputes");
        jdbcTemplate.execute("TRUNCATE TABLE comment_likes");
        jdbcTemplate.execute("TRUNCATE TABLE comments");
        jdbcTemplate.execute("TRUNCATE TABLE credit_records");
        jdbcTemplate.execute("TRUNCATE TABLE credits");
        jdbcTemplate.execute("TRUNCATE TABLE reviews");
        jdbcTemplate.execute("TRUNCATE TABLE order_requests");
        jdbcTemplate.execute("TRUNCATE TABLE orders");
        jdbcTemplate.execute("TRUNCATE TABLE information_likes");
        jdbcTemplate.execute("TRUNCATE TABLE favorites");
        jdbcTemplate.execute("TRUNCATE TABLE content_images");
        jdbcTemplate.execute("TRUNCATE TABLE contents");
        jdbcTemplate.execute("TRUNCATE TABLE images");
        jdbcTemplate.execute("TRUNCATE TABLE users");
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");
    }
}
