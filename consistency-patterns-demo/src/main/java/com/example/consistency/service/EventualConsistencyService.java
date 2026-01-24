package com.example.consistency.service;

import com.example.consistency.dto.OrderRequest;
import com.example.consistency.dto.OrderResponse;
import com.example.consistency.event.OrderCreatedEvent;
import com.example.consistency.model.*;
import com.example.consistency.repository.OrderRepository;
import com.example.consistency.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Eventual Consistency Service.
 * 
 * Uses asynchronous, non-blocking operations via Kafka events.
 * The response is returned IMMEDIATELY, before inventory is updated.
 * 
 * Characteristics:
 * - Low latency (returns immediately)
 * - Eventually consistent (data syncs over time)
 * - Higher throughput under high load
 * - Suitable for: social media, analytics, non-critical operations
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventualConsistencyService {

    private final com.example.consistency.service.strategy.EventualConsistencyStrategy strategy;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    /**
     * Create an order using the Strategy Pattern.
     */
    public OrderResponse createOrder(OrderRequest request) {
        return strategy.processOrder(request);
    }

    /**
     * Get order status (may have changed since creation).
     */
    public OrderResponse getOrderStatus(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        Product product = productRepository.findById(order.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        String explanation = order.getStatus() == OrderStatus.PENDING
                ? "Order is still being processed asynchronously..."
                : "Order processing complete. Final status: " + order.getStatus();

        return buildResponse(order, product, explanation);
    }

    private OrderResponse buildResponse(Order order, Product product, String explanation) {
        return OrderResponse.builder()
                .orderId(order.getId())
                .productId(order.getProductId())
                .productName(product.getName())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus())
                .consistencyMode(order.getConsistencyMode())
                .createdAt(order.getCreatedAt())
                .processingTimeMs(order.getProcessingTimeMs())
                .message(order.getStatusMessage())
                .consistencyExplanation(explanation)
                .build();
    }
}
