package com.example.consistency.service.strategy;

import com.example.consistency.dto.OrderRequest;
import com.example.consistency.dto.OrderResponse;

public interface OrderProcessingStrategy {
    OrderResponse processOrder(OrderRequest request);
}
