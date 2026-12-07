package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 质量检验记录（QMS：来料 IQC / 过程 IPQC / 成品 FQC）。
 */
@Getter
@Setter
@Entity
@Table(name = "quality_inspection", uniqueConstraints = @UniqueConstraint(columnNames = "inspect_no"))
public class QualityInspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inspect_no", nullable = false, length = 40)
    private String inspectNo;

    @Column(name = "work_order_id")
    private Long workOrderId;

    @Column(name = "order_no", length = 40)
    private String orderNo;

    /** IQC / IPQC / FQC */
    @Column(length = 20)
    private String type;

    /** 检验工序：来料检验、涂布、叠片、封装、化成、分容、出货检验… */
    @Column(name = "process_name", length = 50)
    private String processName;

    @Column(name = "sample_qty")
    private Integer sampleQty = 0;

    @Column(name = "pass_qty")
    private Integer passQty = 0;

    @Column(name = "fail_qty")
    private Integer failQty = 0;

    @Column(name = "defect_desc", length = 255)
    private String defectDesc;

    @Column(length = 50)
    private String inspector;

    /** 合格 / 不合格 */
    @Column(length = 20)
    private String result;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "inspected_at")
    private LocalDateTime inspectedAt = LocalDateTime.now();

    /** 一次交验合格率（%） */
    @Transient
    public double getPassRate() {
        if (sampleQty == null || sampleQty == 0) {
            return 0d;
        }
        int pass = passQty == null ? 0 : passQty;
        return pass * 100d / sampleQty;
    }

    /** 不良率 ppm */
    @Transient
    public int getPpm() {
        if (sampleQty == null || sampleQty == 0) {
            return 0;
        }
        int fail = failQty == null ? 0 : failQty;
        return (int) Math.round(fail * 1_000_000d / sampleQty);
    }

    @Column(length = 255)
    private String remark;
}
