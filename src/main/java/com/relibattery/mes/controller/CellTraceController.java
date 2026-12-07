package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.dto.CellBatchRequest;
import com.relibattery.mes.entity.Cell;
import com.relibattery.mes.entity.CellProcess;
import com.relibattery.mes.service.CellTraceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cells")
@RequiredArgsConstructor
public class CellTraceController {

    private final CellTraceService cellTraceService;

    @GetMapping
    public ApiResponse<List<Cell>> list(@RequestParam(required = false) String orderNo,
                                        @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(cellTraceService.list(orderNo, keyword));
    }

    @GetMapping("/{cellCode}")
    public ApiResponse<Map<String, Object>> trace(@PathVariable String cellCode) {
        Cell cell = cellTraceService.findByCode(cellCode);
        List<CellProcess> processes = cellTraceService.processes(cellCode);
        Map<String, Object> map = new HashMap<>();
        map.put("cell", cell);
        map.put("processes", processes);
        return ApiResponse.ok(map);
    }

    @PostMapping("/batch")
    public ApiResponse<Map<String, Object>> batch(@Valid @RequestBody CellBatchRequest req) {
        List<Cell> cells = cellTraceService.generate(req);
        Map<String, Object> map = new HashMap<>();
        map.put("count", cells.size());
        map.put("firstCode", cells.isEmpty() ? null : cells.get(0).getCellCode());
        map.put("lastCode", cells.isEmpty() ? null : cells.get(cells.size() - 1).getCellCode());
        return ApiResponse.ok(map);
    }

    @GetMapping("/recent/{orderNo}")
    public ApiResponse<List<Cell>> byOrder(@PathVariable String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BizException("工单号不能为空");
        }
        return ApiResponse.ok(cellTraceService.list(orderNo, null));
    }
}
