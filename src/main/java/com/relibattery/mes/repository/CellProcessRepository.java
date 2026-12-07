package com.relibattery.mes.repository;

import com.relibattery.mes.entity.CellProcess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CellProcessRepository extends JpaRepository<CellProcess, Long> {

    List<CellProcess> findByCellCodeOrderBySeqNoAsc(String cellCode);

    List<CellProcess> findByCellIdOrderBySeqNoAsc(Long cellId);

    long countByCellCode(String cellCode);
}
