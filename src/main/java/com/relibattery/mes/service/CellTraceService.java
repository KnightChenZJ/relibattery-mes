package com.relibattery.mes.service;

import com.relibattery.mes.common.BizException;
import com.relibattery.mes.dto.CellBatchRequest;
import com.relibattery.mes.entity.Cell;
import com.relibattery.mes.entity.CellProcess;
import com.relibattery.mes.entity.Equipment;
import com.relibattery.mes.entity.Product;
import com.relibattery.mes.entity.WorkOrder;
import com.relibattery.mes.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 电芯追溯服务：按报告 5.5.2 实现"一电芯一码"，覆盖十道关键工序的履历采集。
 */
@Service
@RequiredArgsConstructor
public class CellTraceService {

    /** 十道关键工序：工序名称 / 设备类别关键词 / 典型工艺参数 */
    private static final String[][] PROCESS_DEF = {
            {"搅拌", "双行星搅拌机", "固含量 68%，真空度 -95 kPa"},
            {"涂布", "挤压式涂布机", "面密度 12.5 mg/cm²，车速 30 m/min"},
            {"辊压", "双辊辊压机", "压实密度 3.2 g/cm³，压力 80 t"},
            {"分切", "激光分切机", "分切宽度公差 ±0.1 mm"},
            {"叠片", "高速叠片机", "叠片节拍 0.6 s/片"},
            {"封装", "热压封装机", "封头温度 130 ℃，压力 0.6 MPa"},
            {"注液", "注液机", "半固态电解质 0.35 g"},
            {"化成", "化成柜", "0.05C 恒流化成，512 通道"},
            {"分容", "分容柜", "分容容量分档 ±1.5%"},
            {"检测", "X-Ray 检测机", "在线全检，弯折 R3 mm / 10 万次"}
    };

    private final CellRepository cellRepository;
    private final CellProcessRepository cellProcessRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ProductRepository productRepository;
    private final EquipmentRepository equipmentRepository;

    @Transactional
    public List<Cell> generate(CellBatchRequest req) {
        WorkOrder order = workOrderRepository.findById(req.getWorkOrderId())
                .orElseThrow(() -> new BizException("工单不存在"));
        if ("已完成".equals(order.getStatus()) || "已关闭".equals(order.getStatus())) {
            throw new BizException("该工单已结束，不能继续投产");
        }
        int count = req.getCount();
        if (count > 500) {
            throw new BizException("单次投产数量不超过 500 只");
        }
        Product product = productRepository.findById(order.getProductId()).orElse(null);
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = order.getProductCode() + "-" + today;
        long seq = cellRepository.countByCellCodeStartingWith(prefix) + 1;
        String operator = req.getOperator() == null || req.getOperator().isBlank() ? "系统模拟" : req.getOperator();

        Random random = new Random();
        List<Cell> cells = new ArrayList<>();
        List<CellProcess> processes = new ArrayList<>();
        int okCount = 0;
        int baseCapacity = product != null && product.getCapacityMah() != null ? product.getCapacityMah() : 180;

        for (int i = 0; i < count; i++) {
            Cell cell = new Cell();
            cell.setCellCode(prefix + "-" + String.format("%04d", seq + i));
            cell.setWorkOrderId(order.getId());
            cell.setOrderNo(order.getOrderNo());
            cell.setProductCode(order.getProductCode());
            cell.setCapacityMah(BigDecimal.valueOf(baseCapacity + random.nextInt(7) - 3)
                    .setScale(1, RoundingMode.HALF_UP));
            cell.setVoltage(BigDecimal.valueOf(3.85 + random.nextDouble() * 0.12)
                    .setScale(3, RoundingMode.HALF_UP));
            cell.setInternalResistance(BigDecimal.valueOf(18 + random.nextDouble() * 8)
                    .setScale(2, RoundingMode.HALF_UP));
            boolean ok = random.nextDouble() > 0.015;
            cell.setStatus(ok ? "合格" : "不合格");
            cell.setCreatedAt(LocalDateTime.now().minusMinutes(count - i));
            if (ok) {
                okCount++;
            }
            cells.add(cell);
        }
        cellRepository.saveAll(cells);

        for (Cell cell : cells) {
            LocalDateTime start = cell.getCreatedAt().minusHours(9);
            for (int p = 0; p < PROCESS_DEF.length; p++) {
                String[] def = PROCESS_DEF[p];
                CellProcess cp = new CellProcess();
                cp.setCellId(cell.getId());
                cp.setCellCode(cell.getCellCode());
                cp.setSeqNo(p + 1);
                cp.setProcessName(def[0]);
                cp.setEquipmentCode(findEquipmentCode(def[1]));
                cp.setOperator(operator);
                cp.setParamValue(def[2]);
                cp.setResult("合格".equals(cell.getStatus()) ? "合格" : (p >= 8 ? "不合格" : "合格"));
                cp.setOccurredAt(start.plusMinutes((long) p * 50 + random.nextInt(10)));
                processes.add(cp);
            }
        }
        cellProcessRepository.saveAll(processes);

        order.setActualQty((order.getActualQty() == null ? 0 : order.getActualQty()) + count);
        order.setDefectQty((order.getDefectQty() == null ? 0 : order.getDefectQty()) + (count - okCount));
        if ("已派发".equals(order.getStatus())) {
            order.setStatus("生产中");
        }
        order.setUpdatedAt(LocalDateTime.now());
        workOrderRepository.save(order);
        return cells;
    }

    private String findEquipmentCode(String nameKeyword) {
        return equipmentRepository.findByNameOrderByIdAsc(nameKeyword).stream()
                .findFirst()
                .map(Equipment::getCode)
                .orElse("EQ-UNKNOWN");
    }

    public Cell findByCode(String cellCode) {
        return cellRepository.findByCellCode(cellCode)
                .orElseThrow(() -> new BizException("未找到电芯编码：" + cellCode));
    }

    public List<CellProcess> processes(String cellCode) {
        return cellProcessRepository.findByCellCodeOrderBySeqNoAsc(cellCode);
    }

    public List<Cell> list(String orderNo, String keyword) {
        if (orderNo != null && !orderNo.isBlank()) {
            return cellRepository.findByOrderNoOrderByIdAsc(orderNo);
        }
        if (keyword != null && !keyword.isBlank()) {
            return cellRepository.findByCellCodeContainingOrderByIdDesc(keyword.trim());
        }
        return cellRepository.findTop100ByOrderByIdDesc();
    }
}
