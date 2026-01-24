package com.example.flashsale.repository;

import com.example.flashsale.model.StockOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<StockOrder, Long> {
}
