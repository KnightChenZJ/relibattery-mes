package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 单只电芯档案，实现报告 5.5.2 中"一电芯一码"的全生命周期追溯。
 */
@Getter
@Setter
@Entity
@Table(name = "cell", uniqueConstraints = @UniqueConstraint(columnNames = "cell_code"),
        indexes = @Index(name = "idx_cell_order", columnList = "work_order_id"))
public class Cell {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cell_code", nullable = false, length = 50)
    private String cellCode;

    @Column(name = "work_order_id")
    private Long workOrderId;

    @Column(name = "order_no", length = 40)
    private String orderNo;

    @Column(name = "product_code", length = 30)
    private String productCode;

    /** 合格 / 不合格 / 返工 */
    @Column(length = 20)
    private String status = "合格";

    @Column(name = "capacity_mah", precision = 8, scale = 1)
    private BigDecimal capacityMah;

    /** 电压 V */
    @Column(precision = 8, scale = 3)
    private BigDecimal voltage;

    /** 内阻 mΩ */
    @Column(name = "internal_resistance", precision = 8, scale = 2)
    private BigDecimal internalResistance;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
