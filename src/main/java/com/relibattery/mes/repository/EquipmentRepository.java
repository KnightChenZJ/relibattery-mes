package com.relibattery.mes.repository;

import com.relibattery.mes.entity.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    Optional<Equipment> findByCode(String code);

    List<Equipment> findAllByOrderByIdAsc();

    List<Equipment> findByCategoryOrderByIdAsc(String category);

    long countByStatus(String status);

    List<Equipment> findByNameOrderByIdAsc(String name);
}
