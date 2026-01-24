package com.example.consistency.repository;

import com.example.consistency.model.ConsistencyMode;
import com.example.consistency.model.Order;
import com.example.consistency.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByConsistencyMode(ConsistencyMode mode);

    List<Order> findByStatus(OrderStatus status);

    List<Order> findByProductId(Long productId);
}
