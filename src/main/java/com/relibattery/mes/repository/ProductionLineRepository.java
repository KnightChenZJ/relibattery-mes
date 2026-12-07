package com.relibattery.mes.repository;

import com.relibattery.mes.entity.ProductionLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductionLineRepository extends JpaRepository<ProductionLine, Long> {

    List<ProductionLine> findAllByOrderByIdAsc();
}
