package com.relibattery.mes.repository;

import com.relibattery.mes.entity.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long>, JpaSpecificationExecutor<WorkOrder> {

    Optional<WorkOrder> findByOrderNo(String orderNo);

    long countByOrderNoStartingWith(String prefix);

    List<WorkOrder> findAllByOrderByCreatedAtDesc();

    @Query("select w.status as status, count(w) as cnt from WorkOrder w group by w.status")
    List<Object[]> countByStatus();

    @Query(value = "select w.line_name, coalesce(sum(w.actual_qty),0) from work_order w " +
            "where w.line_name is not null group by w.line_name", nativeQuery = true)
    List<Object[]> sumOutputByLine();

    @Query(value = "select count(*) from work_order w where w.status = '已完成'", nativeQuery = true)
    long countCompleted();

    @Query(value = "select count(*) from work_order w where w.status = '已完成' " +
            "and (w.actual_end is null or date(w.actual_end) <= w.plan_end)", nativeQuery = true)
    long countOnTimeCompleted();

    @Query(value = "select coalesce(sum(w.actual_qty),0) from work_order w where date(w.actual_end) >= :start", nativeQuery = true)
    long sumOutputSince(String start);
}
