package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 电芯工序履历：搅拌→涂布→辊压→分切→叠片→封装→注液→化成→分容→检测。
 */
@Getter
@Setter
@Entity
@Table(name = "cell_process", indexes = @Index(name = "idx_cell_process_cell", columnList = "cell_code"))
public class CellProcess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cell_id")
    private Long cellId;

    @Column(name = "cell_code", length = 50)
    private String cellCode;

    @Column(name = "seq_no")
    private Integer seqNo;

    @Column(name = "process_name", length = 50)
    private String processName;

    @Column(name = "equipment_code", length = 40)
    private String equipmentCode;

    @Column(length = 50)
    private String operator;

    /** 工艺参数，如 涂布面密度 12.5 mg/cm² */
    @Column(name = "param_value", length = 120)
    private String paramValue;

    /** 合格 / 不合格 */
    @Column(length = 20)
    private String result = "合格";

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "occurred_at")
    private LocalDateTime occurredAt = LocalDateTime.now();
}
