package com.example.consistency.controller;

import com.example.consistency.dto.OrderRequest;
import com.example.consistency.dto.OrderResponse;
import com.example.consistency.service.EventualConsistencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Eventual Consistency operations.
 * 
 * Orders return immediately with PENDING status.
 * Inventory is updated asynchronously via Kafka.
 */
@RestController
@RequestMapping("/api/eventual")
@RequiredArgsConstructor
@Tag(name = "Eventual Consistency", description = "Asynchronous, non-blocking operations with eventual consistency")
public class EventualConsistencyController {

    private final EventualConsistencyService eventualConsistencyService;

    @PostMapping("/orders")
    @Operation(summary = "Create order with EVENTUAL consistency", description = "Creates an order asynchronously. Returns IMMEDIATELY with PENDING status. "
            +
            "The inventory update happens later via Kafka event processing. " +
            "Use GET /api/eventual/orders/{id} to check the final status.")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        OrderResponse response = eventualConsistencyService.createOrder(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "Get order status", description = "Check the current status of an order. " +
            "Status may be PENDING (still processing), CONFIRMED, or FAILED.")
    public ResponseEntity<OrderResponse> getOrderStatus(@PathVariable Long orderId) {
        OrderResponse response = eventualConsistencyService.getOrderStatus(orderId);
        return ResponseEntity.ok(response);
    }
}
