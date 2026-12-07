package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.entity.QualityInspection;
import com.relibattery.mes.repository.QualityInspectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quality")
@RequiredArgsConstructor
public class QualityController {

    private final QualityInspectionRepository qualityRepository;

    @GetMapping
    public ApiResponse<List<QualityInspection>> list(@RequestParam(required = false) String type,
                                                     @RequestParam(required = false) String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        List<QualityInspection> list = qualityRepository.findAllByOrderByInspectedAtDesc().stream()
                .filter(q -> type == null || type.isBlank() || type.equals(q.getType()))
                .filter(q -> kw.isEmpty()
                        || (q.getInspectNo() != null && q.getInspectNo().contains(kw))
                        || (q.getOrderNo() != null && q.getOrderNo().contains(kw))
                        || (q.getProcessName() != null && q.getProcessName().contains(kw)))
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        Map<String, Object> map = new HashMap<>();
        List<Object[]> rows = qualityRepository.sumByType();
        long totalSample = 0;
        long totalPass = 0;
        for (Object[] row : rows) {
            String type = (String) row[0];
            long sample = row[1] == null ? 0 : ((Number) row[1]).longValue();
            long pass = row[2] == null ? 0 : ((Number) row[2]).longValue();
            totalSample += sample;
            totalPass += pass;
            Map<String, Object> item = new HashMap<>();
            item.put("type", type);
            item.put("sampleQty", sample);
            item.put("passQty", pass);
            item.put("passRate", sample == 0 ? 0 : Math.round(pass * 1000.0 / sample) / 10.0);
            map.put(type, item);
        }
        map.put("overall", totalSample == 0 ? 0 : Math.round(totalPass * 1000.0 / totalSample) / 10.0);
        return ApiResponse.ok(map);
    }

    @PostMapping
    public ApiResponse<QualityInspection> create(@RequestBody QualityInspection req) {
        if (req.getSampleQty() == null || req.getSampleQty() <= 0) {
            throw new BizException("抽检数量必须大于 0");
        }
        if (req.getPassQty() == null || req.getPassQty() < 0) {
            throw new BizException("合格数量不能为空且不能为负");
        }
        if (req.getPassQty() > req.getSampleQty()) {
            throw new BizException("合格数量不能大于抽检数量");
        }
        req.setFailQty(req.getSampleQty() - req.getPassQty());
        req.setResult(req.getFailQty() == 0 ? "合格" : "不合格");
        if (req.getInspectNo() == null || req.getInspectNo().isBlank()) {
            req.setInspectNo(nextInspectNo());
        }
        if (req.getInspectedAt() == null) {
            req.setInspectedAt(LocalDateTime.now());
        }
        return ApiResponse.ok(qualityRepository.save(req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        qualityRepository.deleteById(id);
        return ApiResponse.ok();
    }

    private String nextInspectNo() {
        String prefix = "QI" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long seq = qualityRepository.countByInspectNoStartingWith(prefix) + 1;
        return prefix + "-" + String.format("%03d", seq);
    }
}
