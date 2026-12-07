package com.relibattery.mes.repository;

import com.relibattery.mes.entity.Cell;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CellRepository extends JpaRepository<Cell, Long> {

    Optional<Cell> findByCellCode(String cellCode);

    List<Cell> findByOrderNoOrderByIdAsc(String orderNo);

    List<Cell> findTop100ByOrderByIdDesc();

    List<Cell> findByCellCodeContainingOrderByIdDesc(String keyword);

    long countByCellCodeStartingWith(String prefix);

    @Query(value = "select date(c.created_at) as d, count(*) from cell c " +
            "where date(c.created_at) >= :start group by date(c.created_at) order by d", nativeQuery = true)
    List<Object[]> countByDaySince(String start);

    @Query(value = "select count(*) from cell c where date(c.created_at) = curdate()", nativeQuery = true)
    long countToday();

    long countByStatus(String status);
}
