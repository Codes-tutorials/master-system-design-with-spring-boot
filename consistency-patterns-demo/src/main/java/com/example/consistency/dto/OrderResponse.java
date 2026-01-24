package com.example.consistency.dto;

import com.example.consistency.model.ConsistencyMode;
import com.example.consistency.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Response DTO for order operations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    private Long orderId;
    private Long productId;
    private String productName;
    private Integer quantity;
    private BigDecimal totalPrice;
    private OrderStatus status;
    private ConsistencyMode consistencyMode;
    private Instant createdAt;
    private Long processingTimeMs;
    private String message;

    /**
     * Explanation of the consistency behavior.
     */
    private String consistencyExplanation;
}
