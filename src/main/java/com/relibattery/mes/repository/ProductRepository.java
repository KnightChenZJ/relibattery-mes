package com.relibattery.mes.repository;

import com.relibattery.mes.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByStatusOrderByIdAsc(String status);

    List<Product> findAllByOrderByIdAsc();
}
