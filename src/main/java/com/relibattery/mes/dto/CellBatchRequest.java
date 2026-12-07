package com.relibattery.mes.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 批量投产（生成电芯追溯档案）参数。
 */
@Data
public class CellBatchRequest {

    @NotNull(message = "工单不能为空")
    private Long workOrderId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    private Integer count;

    private String operator;

    private String remark;
}
