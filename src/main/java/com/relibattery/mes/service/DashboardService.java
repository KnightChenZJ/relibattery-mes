package com.relibattery.mes.service;

import com.relibattery.mes.entity.Equipment;
import com.relibattery.mes.entity.Material;
import com.relibattery.mes.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 经营看板：对应报告 6.4 项目主要运营绩效指标（质量/效率/交付/库存）。
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("MM-dd");

    private final WorkOrderRepository workOrderRepository;
    private final CellRepository cellRepository;
    private final QualityInspectionRepository qualityRepository;
    private final EquipmentRepository equipmentRepository;
    private final MaterialRepository materialRepository;

    public Map<String, Object> overview() {
        String monthStart = LocalDate.now().withDayOfMonth(1).toString();
        String weekStart = LocalDate.now().minusDays(6).toString();

        Map<String, Object> map = new LinkedHashMap<>();

        // 核心 KPI
        long monthOutput = 0;
        for (Object[] row : cellRepository.countByDaySince(monthStart)) {
            monthOutput += ((Number) row[1]).longValue();
        }
        long totalSample = 0;
        long totalPass = 0;
        for (Object[] row : qualityRepository.sumFqcSince(monthStart)) {
            totalSample = row[0] == null ? 0 : ((Number) row[0]).longValue();
            totalPass = row[1] == null ? 0 : ((Number) row[1]).longValue();
        }
        double fqcPassRate = totalSample == 0 ? 0 : Math.round(totalPass * 1000.0 / totalSample) / 10.0;

        List<Equipment> equipments = equipmentRepository.findAllByOrderByIdAsc();
        double avgOee = equipments.stream().mapToDouble(Equipment::getOee).average().orElse(0);
        long running = equipments.stream().filter(e -> "运行".equals(e.getStatus())).count();

        long completed = workOrderRepository.countCompleted();
        long onTime = workOrderRepository.countOnTimeCompleted();
        double onTimeRate = completed == 0 ? 0 : Math.round(onTime * 1000.0 / completed) / 10.0;

        List<Material> materials = materialRepository.findAllByOrderByIdAsc();
        List<Map<String, Object>> lowStock = new ArrayList<>();
        for (Material m : materials) {
            if (m.isLowStock()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("code", m.getCode());
                item.put("name", m.getName());
                item.put("stockQty", m.getStockQty());
                item.put("safetyStock", m.getSafetyStock());
                item.put("unit", m.getUnit());
                lowStock.add(item);
            }
        }
        double avgTurnover = materials.stream()
                .filter(m -> m.getTurnoverDays() > 0)
                .mapToDouble(Material::getTurnoverDays).average().orElse(0);

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("monthOutput", monthOutput);
        kpi.put("todayOutput", cellRepository.countToday());
        kpi.put("fqcPassRate", fqcPassRate);
        kpi.put("oee", Math.round(avgOee * 10) / 10.0);
        kpi.put("onTimeRate", onTimeRate);
        kpi.put("activeOrders", workOrderRepository.countByStatus().stream()
                .filter(r -> "生产中".equals(r[0]) || "已派发".equals(r[0]))
                .mapToLong(r -> ((Number) r[1]).longValue()).sum());
        kpi.put("equipmentTotal", equipments.size());
        kpi.put("equipmentRunning", running);
        kpi.put("lowStockCount", lowStock.size());
        kpi.put("avgTurnoverDays", Math.round(avgTurnover * 10) / 10.0);
        kpi.put("totalCells", cellRepository.count());
        map.put("kpi", kpi);

        // 工单状态分布
        List<Map<String, Object>> orderStatus = new ArrayList<>();
        for (Object[] row : workOrderRepository.countByStatus()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row[0]);
            item.put("value", ((Number) row[1]).longValue());
            orderStatus.add(item);
        }
        map.put("orderStatus", orderStatus);

        // 近 7 日产量趋势
        Map<String, Long> dayCount = new HashMap<>();
        for (Object[] row : cellRepository.countByDaySince(weekStart)) {
            dayCount.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        map.put("outputTrend", fillDays(dayCount, 7));

        // 近 7 日 FQC 一次交验合格率
        Map<String, Double> rateMap = new HashMap<>();
        for (Object[] row : qualityRepository.fqcTrendSince(weekStart)) {
            long sample = row[1] == null ? 0 : ((Number) row[1]).longValue();
            long pass = row[2] == null ? 0 : ((Number) row[2]).longValue();
            rateMap.put(String.valueOf(row[0]),
                    sample == 0 ? 0d : Math.round(pass * 1000.0 / sample) / 10.0);
        }
        List<Map<String, Object>> qualityTrend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            // 当天无成品检验记录时不描点，避免曲线被拉低到 0
            if (!rateMap.containsKey(d.toString())) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.format(MD));
            item.put("value", rateMap.get(d.toString()));
            qualityTrend.add(item);
        }
        map.put("qualityTrend", qualityTrend);

        // 设备状态
        Map<String, Long> eqStatus = new LinkedHashMap<>();
        for (String s : List.of("运行", "待机", "保养", "故障")) {
            eqStatus.put(s, 0L);
        }
        for (Equipment e : equipments) {
            eqStatus.merge(e.getStatus(), 1L, Long::sum);
        }
        List<Map<String, Object>> equipmentStatus = new ArrayList<>();
        eqStatus.forEach((k, v) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", k);
            item.put("value", v);
            equipmentStatus.add(item);
        });
        map.put("equipmentStatus", equipmentStatus);

        // 各产线累计产量
        List<Map<String, Object>> lineOutput = new ArrayList<>();
        for (Object[] row : workOrderRepository.sumOutputByLine()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row[0]);
            item.put("value", ((Number) row[1]).longValue());
            lineOutput.add(item);
        }
        map.put("lineOutput", lineOutput);

        map.put("lowStock", lowStock);
        return map;
    }

    private List<Map<String, Object>> fillDays(Map<String, Long> data, int days) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.format(MD));
            item.put("value", data.getOrDefault(d.toString(), 0L));
            list.add(item);
        }
        return list;
    }
}
