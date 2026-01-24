package com.example.consistency.controller;

import com.example.consistency.dto.OrderRequest;
import com.example.consistency.dto.OrderResponse;
import com.example.consistency.service.StrongConsistencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Strong Consistency operations.
 * 
 * All operations BLOCK until complete.
 */
@RestController
@RequestMapping("/api/strong")
@RequiredArgsConstructor
@Tag(name = "Strong Consistency", description = "Synchronous, blocking operations with immediate consistency")
public class StrongConsistencyController {

    private final StrongConsistencyService strongConsistencyService;

    @PostMapping("/orders")
    @Operation(summary = "Create order with STRONG consistency", description = "Creates an order using synchronous transaction with pessimistic locking. "
            +
            "This request BLOCKS until the order is confirmed and inventory is updated. " +
            "Response time will be higher but data is immediately consistent.")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        OrderResponse response = strongConsistencyService.createOrder(request);
        return ResponseEntity.ok(response);
    }
}
