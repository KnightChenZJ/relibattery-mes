package com.relibattery.mes.service;

import com.relibattery.mes.common.BizException;
import com.relibattery.mes.dto.CompleteRequest;
import com.relibattery.mes.entity.ProductionLine;
import com.relibattery.mes.entity.Product;
import com.relibattery.mes.entity.WorkOrder;
import com.relibattery.mes.repository.ProductionLineRepository;
import com.relibattery.mes.repository.ProductRepository;
import com.relibattery.mes.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final ProductRepository productRepository;
    private final ProductionLineRepository lineRepository;

    @Transactional
    public WorkOrder create(WorkOrder req) {
        if (req.getProductId() == null) {
            throw new BizException("请选择产品型号");
        }
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new BizException("产品型号不存在"));
        if (req.getLineId() == null) {
            throw new BizException("请选择生产线");
        }
        ProductionLine line = lineRepository.findById(req.getLineId())
                .orElseThrow(() -> new BizException("生产线不存在"));
        if (req.getPlanQty() == null || req.getPlanQty() <= 0) {
            throw new BizException("计划数量必须大于 0");
        }
        WorkOrder order = new WorkOrder();
        order.setOrderNo(nextOrderNo());
        order.setProductId(product.getId());
        order.setProductCode(product.getCode());
        order.setProductName(product.getSeries() + " " + product.getSpec());
        order.setLineId(line.getId());
        order.setLineName(line.getName());
        order.setCustomer(req.getCustomer());
        order.setPlanQty(req.getPlanQty());
        order.setPlanStart(req.getPlanStart() == null ? LocalDate.now() : req.getPlanStart());
        order.setPlanEnd(req.getPlanEnd() == null ? LocalDate.now().plusWeeks(4) : req.getPlanEnd());
        order.setPriority(req.getPriority() == null ? "中" : req.getPriority());
        order.setRemark(req.getRemark());
        order.setCreatedBy(req.getCreatedBy());
        order.setStatus("待派发");
        return workOrderRepository.save(order);
    }

    @Transactional
    public WorkOrder update(Long id, WorkOrder req) {
        WorkOrder order = get(id);
        if (!"待派发".equals(order.getStatus())) {
            throw new BizException("仅待派发状态的工单允许修改");
        }
        if (req.getProductId() != null) {
            Product product = productRepository.findById(req.getProductId())
                    .orElseThrow(() -> new BizException("产品型号不存在"));
            order.setProductId(product.getId());
            order.setProductCode(product.getCode());
            order.setProductName(product.getSeries() + " " + product.getSpec());
        }
        if (req.getLineId() != null) {
            ProductionLine line = lineRepository.findById(req.getLineId())
                    .orElseThrow(() -> new BizException("生产线不存在"));
            order.setLineId(line.getId());
            order.setLineName(line.getName());
        }
        if (req.getPlanQty() != null && req.getPlanQty() > 0) {
            order.setPlanQty(req.getPlanQty());
        }
        if (req.getCustomer() != null) {
            order.setCustomer(req.getCustomer());
        }
        if (req.getPlanStart() != null) {
            order.setPlanStart(req.getPlanStart());
        }
        if (req.getPlanEnd() != null) {
            order.setPlanEnd(req.getPlanEnd());
        }
        if (req.getPriority() != null) {
            order.setPriority(req.getPriority());
        }
        if (req.getRemark() != null) {
            order.setRemark(req.getRemark());
        }
        order.setUpdatedAt(LocalDateTime.now());
        return workOrderRepository.save(order);
    }

    @Transactional
    public WorkOrder changeStatus(Long id, String target) {
        WorkOrder order = get(id);
        String current = order.getStatus();
        switch (target) {
            case "已派发" -> {
                if (!"待派发".equals(current)) {
                    throw new BizException("仅待派发工单可派发");
                }
            }
            case "生产中" -> {
                if (!"已派发".equals(current)) {
                    throw new BizException("仅已派发工单可开工");
                }
            }
            case "已完成" -> {
                if (!"生产中".equals(current)) {
                    throw new BizException("仅生产中工单可完工");
                }
                order.setActualEnd(LocalDateTime.now());
            }
            case "已关闭" -> {
                if ("已完成".equals(current)) {
                    throw new BizException("已完成工单不能关闭");
                }
            }
            default -> throw new BizException("不支持的状态：" + target);
        }
        order.setStatus(target);
        order.setUpdatedAt(LocalDateTime.now());
        return workOrderRepository.save(order);
    }

    @Transactional
    public WorkOrder reportProgress(Long id, CompleteRequest req) {
        WorkOrder order = get(id);
        if (!"生产中".equals(order.getStatus()) && !"已派发".equals(order.getStatus())) {
            throw new BizException("当前状态不允许报工");
        }
        int actual = req.getActualQty() == null ? 0 : req.getActualQty();
        int defect = req.getDefectQty() == null ? 0 : req.getDefectQty();
        if (actual < 0 || defect < 0) {
            throw new BizException("报工数量不能为负");
        }
        if (actual + defect > order.getPlanQty()) {
            throw new BizException("报工数量超出计划数量");
        }
        order.setActualQty(actual);
        order.setDefectQty(defect);
        order.setUpdatedAt(LocalDateTime.now());
        return workOrderRepository.save(order);
    }

    @Transactional
    public void delete(Long id) {
        workOrderRepository.deleteById(id);
    }

    public WorkOrder get(Long id) {
        return workOrderRepository.findById(id).orElseThrow(() -> new BizException("工单不存在"));
    }

    public List<WorkOrder> listAll() {
        return workOrderRepository.findAllByOrderByCreatedAtDesc();
    }

    private String nextOrderNo() {
        String prefix = "WO" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long seq = workOrderRepository.countByOrderNoStartingWith(prefix) + 1;
        return prefix + "-" + String.format("%03d", seq);
    }
}
