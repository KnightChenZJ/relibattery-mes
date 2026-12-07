package com.relibattery.mes.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 物料出入库参数。
 */
@Data
public class StockRequest {

    @NotNull(message = "物料不能为空")
    private Long materialId;

    @NotBlank(message = "出入库类型不能为空")
    private String type;

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0.01", message = "数量必须大于 0")
    private BigDecimal qty;

    private String operator;

    private String remark;
}
