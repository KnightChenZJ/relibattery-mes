package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.entity.Product;
import com.relibattery.mes.entity.ProductionLine;
import com.relibattery.mes.repository.ProductRepository;
import com.relibattery.mes.repository.ProductionLineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/base")
@RequiredArgsConstructor
public class BaseDataController {

    private final ProductRepository productRepository;
    private final ProductionLineRepository lineRepository;

    @GetMapping("/products")
    public ApiResponse<List<Product>> products() {
        return ApiResponse.ok(productRepository.findAllByOrderByIdAsc());
    }

    @PostMapping("/products")
    public ApiResponse<Product> saveProduct(@RequestBody Product req) {
        if (req.getCode() == null || req.getCode().isBlank()) {
            throw new BizException("产品编码不能为空");
        }
        if (req.getId() != null) {
            Product old = productRepository.findById(req.getId())
                    .orElseThrow(() -> new BizException("产品不存在"));
            old.setCode(req.getCode());
            old.setSeries(req.getSeries());
            old.setModelName(req.getModelName());
            old.setSpec(req.getSpec());
            old.setCapacityMah(req.getCapacityMah());
            old.setEnergyDensity(req.getEnergyDensity());
            old.setApplication(req.getApplication());
            old.setStatus(req.getStatus() == null ? old.getStatus() : req.getStatus());
            return ApiResponse.ok(productRepository.save(old));
        }
        return ApiResponse.ok(productRepository.save(req));
    }

    @DeleteMapping("/products/{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id) {
        productRepository.deleteById(id);
        return ApiResponse.ok();
    }

    @GetMapping("/lines")
    public ApiResponse<List<ProductionLine>> lines() {
        return ApiResponse.ok(lineRepository.findAllByOrderByIdAsc());
    }
}
