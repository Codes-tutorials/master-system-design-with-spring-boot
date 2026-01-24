package com.example.consistency.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Event published when inventory is updated (after processing order).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryUpdatedEvent {

    private Long orderId;
    private Long productId;
    private Integer quantityChanged;
    private Integer newQuantity;
    private boolean success;
    private String message;
    private Instant processedAt;
}
