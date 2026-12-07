package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.dto.CompleteRequest;
import com.relibattery.mes.entity.WorkOrder;
import com.relibattery.mes.repository.ProductionLineRepository;
import com.relibattery.mes.repository.ProductRepository;
import com.relibattery.mes.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;
    private final ProductRepository productRepository;
    private final ProductionLineRepository lineRepository;

    @GetMapping
    public ApiResponse<List<WorkOrder>> list(@RequestParam(required = false) String status,
                                             @RequestParam(required = false) String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        List<WorkOrder> list = workOrderService.listAll().stream()
                .filter(o -> status == null || status.isBlank() || status.equals(o.getStatus()))
                .filter(o -> kw.isEmpty()
                        || (o.getOrderNo() != null && o.getOrderNo().contains(kw))
                        || (o.getProductName() != null && o.getProductName().contains(kw))
                        || (o.getCustomer() != null && o.getCustomer().contains(kw)))
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/options")
    public ApiResponse<Map<String, Object>> options() {
        Map<String, Object> map = new HashMap<>();
        map.put("products", productRepository.findAllByOrderByIdAsc());
        map.put("lines", lineRepository.findAllByOrderByIdAsc());
        return ApiResponse.ok(map);
    }

    @GetMapping("/{id}")
    public ApiResponse<WorkOrder> detail(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.get(id));
    }

    @PostMapping
    public ApiResponse<WorkOrder> create(@RequestBody WorkOrder req) {
        return ApiResponse.ok(workOrderService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<WorkOrder> update(@PathVariable Long id, @RequestBody WorkOrder req) {
        return ApiResponse.ok(workOrderService.update(id, req));
    }

    @PostMapping("/{id}/status")
    public ApiResponse<WorkOrder> changeStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.ok(workOrderService.changeStatus(id, status));
    }

    @PostMapping("/{id}/progress")
    public ApiResponse<WorkOrder> report(@PathVariable Long id, @RequestBody CompleteRequest req) {
        return ApiResponse.ok(workOrderService.reportProgress(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        WorkOrder order = workOrderService.get(id);
        if (!"待派发".equals(order.getStatus())) {
            throw new BizException("仅待派发工单可以删除");
        }
        workOrderService.delete(id);
        return ApiResponse.ok();
    }
}
