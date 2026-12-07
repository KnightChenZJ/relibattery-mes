package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.dto.StockRequest;
import com.relibattery.mes.entity.Material;
import com.relibattery.mes.entity.StockMovement;
import com.relibattery.mes.repository.MaterialRepository;
import com.relibattery.mes.repository.StockMovementRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final MaterialRepository materialRepository;
    private final StockMovementRepository movementRepository;

    @GetMapping
    public ApiResponse<List<Material>> list(@RequestParam(required = false) String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        List<Material> list = materialRepository.findAllByOrderByIdAsc().stream()
                .filter(m -> kw.isEmpty() || m.getName().contains(kw) || m.getCode().contains(kw))
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/movements")
    public ApiResponse<List<StockMovement>> movements() {
        return ApiResponse.ok(movementRepository.findTop50ByOrderByCreatedAtDesc());
    }

    @PostMapping("/stock")
    @Transactional
    public ApiResponse<Material> stock(@Valid @RequestBody StockRequest req) {
        Material material = materialRepository.findById(req.getMaterialId())
                .orElseThrow(() -> new BizException("物料不存在"));
        BigDecimal qty = req.getQty();
        if ("入库".equals(req.getType())) {
            material.setStockQty(material.getStockQty().add(qty));
        } else if ("出库".equals(req.getType())) {
            if (material.getStockQty().compareTo(qty) < 0) {
                throw new BizException("库存不足，当前库存 " + material.getStockQty() + material.getUnit());
            }
            material.setStockQty(material.getStockQty().subtract(qty));
        } else {
            throw new BizException("出入库类型仅支持 入库/出库");
        }
        material.setUpdatedAt(LocalDateTime.now());
        materialRepository.save(material);

        StockMovement mv = new StockMovement();
        mv.setMaterialId(material.getId());
        mv.setMaterialCode(material.getCode());
        mv.setMaterialName(material.getName());
        mv.setType(req.getType());
        mv.setQty(qty);
        mv.setOperator(req.getOperator());
        mv.setRemark(req.getRemark());
        movementRepository.save(mv);
        return ApiResponse.ok(material);
    }
}
