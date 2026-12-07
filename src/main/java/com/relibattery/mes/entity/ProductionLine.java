package com.relibattery.mes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * 生产线（对应报告 1.1.4：中试线 1 条、量产线 2 条）。
 */
@Getter
@Setter
@Entity
@Table(name = "production_line", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class ProductionLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(length = 50)
    private String name;

    /** 中试线 / 量产线 */
    @Column(length = 20)
    private String type;

    /** 年产能（万只） */
    @Column(name = "annual_capacity")
    private Integer annualCapacity;

    /** 洁净等级要求 */
    @Column(name = "clean_level", length = 30)
    private String cleanLevel;

    /** 运行 / 停用 */
    @Column(length = 20)
    private String status = "运行";
}
