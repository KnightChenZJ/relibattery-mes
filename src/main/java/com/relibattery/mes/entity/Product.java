package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 产品型号（对应报告表 3-4 项目产品方案表：RL-W / RL-W Pro / RL-E / RL-G / RL-R / RL-M）。
 */
@Getter
@Setter
@Entity
@Table(name = "product", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    /** 产品系列 */
    @Column(length = 30)
    private String series;

    @Column(name = "model_name", length = 50)
    private String modelName;

    /** 典型规格 例：30×20×2.0 mm */
    @Column(length = 50)
    private String spec;

    /** 容量 mAh */
    @Column(name = "capacity_mah")
    private Integer capacityMah;

    /** 能量密度 Wh/L */
    @Column(name = "energy_density")
    private Integer energyDensity;

    /** 主要应用 */
    @Column(length = 60)
    private String application;

    /** 状态：量产 / 中试 / 停用 */
    @Column(length = 20)
    private String status = "量产";

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
