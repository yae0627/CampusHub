package com.campushub.campusbackend.model.order;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体类
 */
@Entity
@Table(name = "orders") // MySQL中order是保留关键字，表名必须加s变成orders
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // 订单主键ID，数据库自动递增

    @Column(nullable = false)
    private Long demandId; // 关联的需求内容ID

    @Column(nullable = false)
    private Long providerId; // 服务方(接单人)的用户ID

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OrderStatus status = OrderStatus.CREATED; // 引入你刚建好的状态机，默认是已创建

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount; // 订单报酬金额 (涉及金额严禁使用浮点数，必须用BigDecimal)

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createTime; // 订单创建时间 (底层自动生成)

    @UpdateTimestamp
    private LocalDateTime updateTime; // 订单最后更新时间 (底层自动更新)
}