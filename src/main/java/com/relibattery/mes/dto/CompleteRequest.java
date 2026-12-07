package com.relibattery.mes.dto;

import lombok.Data;

/**
 * 生产报工 / 工单完成参数。
 */
@Data
public class CompleteRequest {

    private Integer actualQty;

    private Integer defectQty;

    private String remark;
}
