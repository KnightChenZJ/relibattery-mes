package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 关键工艺设备台账（对应报告附表 4：86 台套关键工艺设备）。
 */
@Getter
@Setter
@Entity
@Table(name = "equipment", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(length = 60)
    private String name;

    /** 型号 / 能力 */
    @Column(length = 60)
    private String model;

    /** 前段 / 中段 / 后段 / 公用及检测 */
    @Column(length = 20)
    private String category;

    @Column(name = "line_id")
    private Long lineId;

    @Column(name = "line_name", length = 50)
    private String lineName;

    /** 运行 / 待机 / 保养 / 故障 */
    @Column(length = 20)
    private String status = "待机";

    /** 累计运行工时 h */
    @Column(name = "run_hours", precision = 10, scale = 1)
    private BigDecimal runHours = BigDecimal.ZERO;

    /** 累计停机工时 h */
    @Column(name = "downtime_hours", precision = 10, scale = 1)
    private BigDecimal downtimeHours = BigDecimal.ZERO;

    /** 理论产能（只） */
    @Column(name = "ideal_output")
    private Integer idealOutput = 0;

    /** 实际产出（只） */
    @Column(name = "actual_output")
    private Integer actualOutput = 0;

    /** 良品产出（只） */
    @Column(name = "good_output")
    private Integer goodOutput = 0;

    /** 设备单价（万元） */
    @Column(name = "unit_price", precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Column(name = "install_date")
    private LocalDate installDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Column(name = "last_maintain_date")
    private LocalDate lastMaintainDate;

    /** OEE = 时间开动率 × 性能开动率 × 合格品率 */
    @Transient
    public double getOee() {
        BigDecimal run = runHours == null ? BigDecimal.ZERO : runHours;
        BigDecimal down = downtimeHours == null ? BigDecimal.ZERO : downtimeHours;
        double total = run.add(down).doubleValue();
        if (total <= 0 || actualOutput == null || actualOutput <= 0 || idealOutput == null || idealOutput <= 0) {
            return 0d;
        }
        double availability = run.doubleValue() / total;
        double performance = Math.min(1d, actualOutput * 1.0 / idealOutput);
        double quality = Math.min(1d, goodOutput * 1.0 / actualOutput);
        return availability * performance * quality * 100;
    }
}
