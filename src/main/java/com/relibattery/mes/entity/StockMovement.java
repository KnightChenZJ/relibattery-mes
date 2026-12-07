package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 出入库流水。
 */
@Getter
@Setter
@Entity
@Table(name = "stock_movement", indexes = @Index(name = "idx_move_material", columnList = "material_id"))
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "material_id")
    private Long materialId;

    @Column(name = "material_code", length = 40)
    private String materialCode;

    @Column(name = "material_name", length = 60)
    private String materialName;

    /** 入库 / 出库 */
    @Column(length = 20)
    private String type;

    @Column(precision = 12, scale = 2)
    private BigDecimal qty;

    @Column(length = 50)
    private String operator;

    @Column(length = 200)
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
