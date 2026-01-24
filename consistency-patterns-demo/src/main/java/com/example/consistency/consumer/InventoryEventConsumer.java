package com.example.consistency.consumer;

import com.example.consistency.event.InventoryUpdatedEvent;
import com.example.consistency.event.OrderCreatedEvent;
import com.example.consistency.model.Inventory;
import com.example.consistency.model.Order;
import com.example.consistency.model.OrderStatus;
import com.example.consistency.repository.InventoryRepository;
import com.example.consistency.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Kafka consumer for processing order events and updating inventory.
 * 
 * This demonstrates the eventual consistency pattern:
 * - Events are processed asynchronously
 * - Order status is updated after inventory processing
 * - If processing fails, compensation logic can retry or mark as failed
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventConsumer {

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final KafkaTemplate<String, InventoryUpdatedEvent> kafkaTemplate;

    @Value("${app.kafka.topics.inventory-updated}")
    private String inventoryUpdatedTopic;

    @Value("${app.processing-delay:0}")
    private long processingDelay;

    /**
     * Process order created events and update inventory.
     * 
     * This runs ASYNCHRONOUSLY after the order API has already returned.
     * The customer sees PENDING status until this completes.
     */
    @KafkaListener(topics = "${app.kafka.topics.order-created}", groupId = "inventory-consumer-group")
    @Transactional
    public void handleOrderCreatedEvent(OrderCreatedEvent event) {
        log.info("[EVENTUAL-CONSUMER] Received OrderCreatedEvent for order {}", event.getOrderId());

        // Simulate async processing delay
        simulateProcessingDelay();

        try {
            // Find inventory
            Inventory inventory = inventoryRepository.findByProductId(event.getProductId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Inventory not found for product: " + event.getProductId()));

            // Check stock availability
            if (!inventory.hasAvailableStock(event.getQuantity())) {
                log.warn("[EVENTUAL-CONSUMER] Insufficient stock for order {}. Available: {}, Requested: {}",
                        event.getOrderId(), inventory.getAvailableQuantity(), event.getQuantity());

                updateOrderStatus(event.getOrderId(), OrderStatus.FAILED,
                        "Insufficient stock. Available: " + inventory.getAvailableQuantity());

                publishInventoryEvent(event, inventory, false, "Insufficient stock");
                return;
            }

            // Update inventory
            int oldQuantity = inventory.getQuantity();
            inventory.setQuantity(inventory.getQuantity() - event.getQuantity());
            inventoryRepository.save(inventory);

            log.info("[EVENTUAL-CONSUMER] Inventory updated for order {}: {} -> {}",
                    event.getOrderId(), oldQuantity, inventory.getQuantity());

            // Update order status to CONFIRMED
            updateOrderStatus(event.getOrderId(), OrderStatus.CONFIRMED,
                    "Order confirmed - inventory updated asynchronously");

            // Publish success event
            publishInventoryEvent(event, inventory, true, "Inventory updated successfully");

        } catch (Exception e) {
            log.error("[EVENTUAL-CONSUMER] Error processing order {}: {}", event.getOrderId(), e.getMessage());
            updateOrderStatus(event.getOrderId(), OrderStatus.FAILED, "Processing error: " + e.getMessage());
        }
    }

    private void updateOrderStatus(Long orderId, OrderStatus status, String message) {
        orderRepository.findById(orderId).ifPresent(order -> {
            order.setStatus(status);
            order.setStatusMessage(message);
            order.setUpdatedAt(Instant.now());
            orderRepository.save(order);
            log.info("[EVENTUAL-CONSUMER] Order {} status updated to {}", orderId, status);
        });
    }

    private void publishInventoryEvent(OrderCreatedEvent orderEvent, Inventory inventory,
            boolean success, String message) {
        InventoryUpdatedEvent event = InventoryUpdatedEvent.builder()
                .orderId(orderEvent.getOrderId())
                .productId(orderEvent.getProductId())
                .quantityChanged(orderEvent.getQuantity())
                .newQuantity(inventory.getQuantity())
                .success(success)
                .message(message)
                .processedAt(Instant.now())
                .build();

        kafkaTemplate.send(inventoryUpdatedTopic, String.valueOf(orderEvent.getOrderId()), event);
    }

    private void simulateProcessingDelay() {
        if (processingDelay > 0) {
            try {
                log.debug("[EVENTUAL-CONSUMER] Simulating async processing delay of {}ms", processingDelay);
                Thread.sleep(processingDelay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
