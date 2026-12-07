package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 生产工单（MES 核心对象：工单派发、在制品追踪、产出统计）。
 */
@Getter
@Setter
@Entity
@Table(name = "work_order", uniqueConstraints = @UniqueConstraint(columnNames = "order_no"))
public class WorkOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, length = 40)
    private String orderNo;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "product_code", length = 30)
    private String productCode;

    @Column(name = "product_name", length = 60)
    private String productName;

    @Column(name = "line_id")
    private Long lineId;

    @Column(name = "line_name", length = 50)
    private String lineName;

    /** 客户（对应表 3-2 客户意向及验证进展） */
    @Column(length = 80)
    private String customer;

    @Column(name = "plan_qty")
    private Integer planQty;

    @Column(name = "actual_qty")
    private Integer actualQty = 0;

    @Column(name = "defect_qty")
    private Integer defectQty = 0;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Column(name = "plan_start")
    private LocalDate planStart;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Column(name = "plan_end")
    private LocalDate planEnd;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "actual_end")
    private LocalDateTime actualEnd;

    /** 待派发 / 已派发 / 生产中 / 已完成 / 已关闭 */
    @Column(length = 20)
    private String status = "待派发";

    /** 高 / 中 / 低 */
    @Column(length = 10)
    private String priority = "中";

    @Column(length = 255)
    private String remark;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
}
