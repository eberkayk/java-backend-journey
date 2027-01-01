package com.eberkayk.orderapi;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Integer> {
    boolean existsByProductId(Integer productId);
}
