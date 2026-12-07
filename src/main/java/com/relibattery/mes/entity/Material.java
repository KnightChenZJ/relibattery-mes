package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 原辅材料库存（WMS：正极、锂负极、固态电解质、铝塑膜等关键材料）。
 */
@Getter
@Setter
@Entity
@Table(name = "material", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(length = 60)
    private String name;

    /** 正极材料 / 负极材料 / 电解质 / 封装材料 / 辅材 */
    @Column(length = 30)
    private String category;

    @Column(length = 10)
    private String unit;

    @Column(name = "stock_qty", precision = 12, scale = 2)
    private BigDecimal stockQty = BigDecimal.ZERO;

    @Column(name = "safety_stock", precision = 12, scale = 2)
    private BigDecimal safetyStock = BigDecimal.ZERO;

    /** 日均耗用量 */
    @Column(name = "avg_daily_usage", precision = 12, scale = 2)
    private BigDecimal avgDailyUsage = BigDecimal.ZERO;

    /** 单价（元/单位） */
    @Column(name = "unit_price", precision = 12, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(length = 80)
    private String supplier;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    /** 库存周转天数 = 当前库存 / 日均耗用量 */
    @Transient
    public double getTurnoverDays() {
        if (avgDailyUsage == null || avgDailyUsage.doubleValue() <= 0 || stockQty == null) {
            return 0d;
        }
        return Math.round(stockQty.doubleValue() / avgDailyUsage.doubleValue() * 10d) / 10d;
    }

    @Transient
    public boolean isLowStock() {
        return stockQty != null && safetyStock != null && stockQty.compareTo(safetyStock) < 0;
    }
}
