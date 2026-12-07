package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.entity.Equipment;
import com.relibattery.mes.repository.EquipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/equipments")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentRepository equipmentRepository;

    @GetMapping
    public ApiResponse<List<Equipment>> list(@RequestParam(required = false) String category,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        List<Equipment> list = equipmentRepository.findAllByOrderByIdAsc().stream()
                .filter(e -> category == null || category.isBlank() || category.equals(e.getCategory()))
                .filter(e -> status == null || status.isBlank() || status.equals(e.getStatus()))
                .filter(e -> kw.isEmpty() || e.getName().contains(kw) || e.getCode().contains(kw))
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        List<Equipment> all = equipmentRepository.findAllByOrderByIdAsc();
        double avgOee = all.stream().mapToDouble(Equipment::getOee).average().orElse(0);
        Map<String, Long> statusCount = new HashMap<>();
        for (Equipment e : all) {
            statusCount.merge(e.getStatus(), 1L, Long::sum);
        }
        Map<String, Object> map = new HashMap<>();
        map.put("total", all.size());
        map.put("avgOee", Math.round(avgOee * 10) / 10.0);
        map.put("statusCount", statusCount);
        return ApiResponse.ok(map);
    }

    @PostMapping("/{id}/status")
    public ApiResponse<Equipment> changeStatus(@PathVariable Long id, @RequestParam String status) {
        Equipment eq = equipmentRepository.findById(id).orElseThrow(() -> new BizException("设备不存在"));
        eq.setStatus(status);
        return ApiResponse.ok(equipmentRepository.save(eq));
    }

    @PostMapping("/{id}/maintain")
    public ApiResponse<Equipment> maintain(@PathVariable Long id) {
        Equipment eq = equipmentRepository.findById(id).orElseThrow(() -> new BizException("设备不存在"));
        eq.setLastMaintainDate(LocalDate.now());
        eq.setStatus("待机");
        java.math.BigDecimal down = eq.getDowntimeHours() == null ? java.math.BigDecimal.ZERO : eq.getDowntimeHours();
        eq.setDowntimeHours(down.add(java.math.BigDecimal.valueOf(2)));
        return ApiResponse.ok(equipmentRepository.save(eq));
    }

    @PutMapping("/{id}")
    public ApiResponse<Equipment> update(@PathVariable Long id, @RequestBody Equipment req) {
        Equipment eq = equipmentRepository.findById(id).orElseThrow(() -> new BizException("设备不存在"));
        if (req.getName() != null) {
            eq.setName(req.getName());
        }
        if (req.getModel() != null) {
            eq.setModel(req.getModel());
        }
        if (req.getStatus() != null) {
            eq.setStatus(req.getStatus());
        }
        if (req.getRunHours() != null) {
            eq.setRunHours(req.getRunHours());
        }
        if (req.getDowntimeHours() != null) {
            eq.setDowntimeHours(req.getDowntimeHours());
        }
        if (req.getIdealOutput() != null) {
            eq.setIdealOutput(req.getIdealOutput());
        }
        if (req.getActualOutput() != null) {
            eq.setActualOutput(req.getActualOutput());
        }
        if (req.getGoodOutput() != null) {
            eq.setGoodOutput(req.getGoodOutput());
        }
        return ApiResponse.ok(equipmentRepository.save(eq));
    }
}
