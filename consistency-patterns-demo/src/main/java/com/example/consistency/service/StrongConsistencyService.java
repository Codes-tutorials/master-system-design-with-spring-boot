package com.example.consistency.service;

import com.example.consistency.dto.OrderRequest;
import com.example.consistency.dto.OrderResponse;
import com.example.consistency.model.*;
import com.example.consistency.repository.InventoryRepository;
import com.example.consistency.repository.OrderRepository;
import com.example.consistency.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Strong Consistency Service.
 * 
 * Uses synchronous, blocking operations with pessimistic locking.
 * The response is only returned after ALL operations complete successfully.
 * 
 * Characteristics:
 * - Higher latency (blocks until complete)
 * - Guaranteed consistency (all-or-nothing)
 * - Lower throughput under high load
 * - Suitable for: financial transactions, critical inventory
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StrongConsistencyService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    @Value("${app.processing-delay:0}")
    private long processingDelay;

    /**
     * Create an order with STRONG CONSISTENCY.
     * 
     * This method:
     * 1. Acquires a pessimistic lock on the inventory row
     * 2. Validates stock availability
     * 3. Updates inventory
     * 4. Creates the order
     * 5. Commits the transaction
     * 
     * The caller BLOCKS until all steps complete.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public OrderResponse createOrder(OrderRequest request) {
        long startTime = System.currentTimeMillis();

        log.info("[STRONG] Starting order creation for product {} with quantity {}",
                request.getProductId(), request.getQuantity());

        // 1. Find product
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + request.getProductId()));

        // 2. Acquire pessimistic lock on inventory and check stock
        log.info("[STRONG] Acquiring pessimistic lock on inventory...");
        Inventory inventory = inventoryRepository.findByProductIdWithLock(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Inventory not found for product: " + request.getProductId()));

        // 3. Simulate processing delay (for demonstration)
        simulateProcessingDelay();

        // 4. Check stock availability
        if (!inventory.hasAvailableStock(request.getQuantity())) {
            log.warn("[STRONG] Insufficient stock. Available: {}, Requested: {}",
                    inventory.getAvailableQuantity(), request.getQuantity());
            throw new IllegalStateException("Insufficient stock. Available: " + inventory.getAvailableQuantity());
        }

        // 5. Reserve and confirm stock (atomic within transaction)
        log.info("[STRONG] Deducting {} units from inventory (current: {})",
                request.getQuantity(), inventory.getQuantity());
        inventory.setQuantity(inventory.getQuantity() - request.getQuantity());
        inventoryRepository.save(inventory);

        // 6. Create confirmed order
        Order order = Order.builder()
                .productId(product.getId())
                .quantity(request.getQuantity())
                .totalPrice(product.getPrice().multiply(java.math.BigDecimal.valueOf(request.getQuantity())))
                .status(OrderStatus.CONFIRMED)
                .consistencyMode(ConsistencyMode.STRONG)
                .processingTimeMs(System.currentTimeMillis() - startTime)
                .statusMessage("Order confirmed with strong consistency - inventory updated atomically")
                .build();

        order = orderRepository.save(order);

        log.info("[STRONG] Order {} CONFIRMED in {}ms. New inventory: {}",
                order.getId(), order.getProcessingTimeMs(), inventory.getQuantity());

        return buildResponse(order, product,
                "STRONG CONSISTENCY: This request BLOCKED until the database transaction completed. " +
                        "The order and inventory were updated atomically - either both succeed or both fail. " +
                        "Processing time: " + order.getProcessingTimeMs() + "ms");
    }

    private void simulateProcessingDelay() {
        if (processingDelay > 0) {
            try {
                log.debug("[STRONG] Simulating processing delay of {}ms", processingDelay);
                Thread.sleep(processingDelay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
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
