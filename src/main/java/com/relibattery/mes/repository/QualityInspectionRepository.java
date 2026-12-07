package com.relibattery.mes.repository;

import com.relibattery.mes.entity.QualityInspection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface QualityInspectionRepository extends JpaRepository<QualityInspection, Long> {

    Optional<QualityInspection> findByInspectNo(String inspectNo);

    List<QualityInspection> findAllByOrderByInspectedAtDesc();

    List<QualityInspection> findByOrderNoOrderByInspectedAtDesc(String orderNo);

    long countByInspectNoStartingWith(String prefix);

    @Query(value = "select coalesce(sum(q.sample_qty),0), coalesce(sum(q.pass_qty),0) " +
            "from quality_inspection q where q.type = 'FQC' and date(q.inspected_at) >= :start", nativeQuery = true)
    List<Object[]> sumFqcSince(String start);

    @Query(value = "select date(q.inspected_at) as d, sum(q.sample_qty), sum(q.pass_qty) " +
            "from quality_inspection q where q.type = 'FQC' and date(q.inspected_at) >= :start " +
            "group by date(q.inspected_at) order by d", nativeQuery = true)
    List<Object[]> fqcTrendSince(String start);

    @Query(value = "select q.type, count(*) from quality_inspection q group by q.type", nativeQuery = true)
    List<Object[]> countByType();

    @Query(value = "select q.type, sum(q.sample_qty), sum(q.pass_qty) from quality_inspection q group by q.type", nativeQuery = true)
    List<Object[]> sumByType();
}
