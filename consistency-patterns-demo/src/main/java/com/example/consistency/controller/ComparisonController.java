package com.example.consistency.controller;

import com.example.consistency.model.Inventory;
import com.example.consistency.model.Order;
import com.example.consistency.model.Product;
import com.example.consistency.repository.InventoryRepository;
import com.example.consistency.repository.OrderRepository;
import com.example.consistency.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for comparing strong vs eventual consistency patterns.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Comparison", description = "Compare consistency patterns and view data")
public class ComparisonController {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    @GetMapping("/compare")
    @Operation(summary = "Compare Strong vs Eventual Consistency patterns")
    public ResponseEntity<Map<String, Object>> compare() {
        Map<String, Object> comparison = new HashMap<>();

        // Strong Consistency explanation
        Map<String, Object> strong = new HashMap<>();
        strong.put("endpoint", "POST /api/strong/orders");
        strong.put("behavior", "BLOCKS until transaction completes");
        strong.put("responseTime", "Higher (waits for DB lock + commit)");
        strong.put("dataState", "ALWAYS consistent after response");
        strong.put("orderStatus", "CONFIRMED or error thrown");
        strong.put("useCases", List.of(
                "Financial transactions",
                "Critical inventory management",
                "Banking operations",
                "Booking systems with limited seats"));
        strong.put("tradeoffs", List.of(
                "Higher latency",
                "Lower throughput under load",
                "Potential deadlocks with high concurrency"));

        // Eventual Consistency explanation
        Map<String, Object> eventual = new HashMap<>();
        eventual.put("endpoint", "POST /api/eventual/orders");
        eventual.put("behavior", "Returns IMMEDIATELY");
        eventual.put("responseTime", "Very low (no waiting)");
        eventual.put("dataState", "Temporarily inconsistent, becomes consistent later");
        eventual.put("orderStatus", "PENDING initially, then CONFIRMED/FAILED");
        eventual.put("useCases", List.of(
                "Social media likes/shares",
                "Analytics and logging",
                "Email notifications",
                "Non-critical updates"));
        eventual.put("tradeoffs", List.of(
                "Data may be stale temporarily",
                "Need to handle compensation/rollback",
                "More complex error handling"));

        comparison.put("strongConsistency", strong);
        comparison.put("eventualConsistency", eventual);
        comparison.put("recommendation", "Choose based on business requirements: " +
                "Use STRONG for critical operations, EVENTUAL for high-throughput non-critical operations.");

        return ResponseEntity.ok(comparison);
    }

    @GetMapping("/products")
    @Operation(summary = "Get all products with inventory")
    public ResponseEntity<List<Map<String, Object>>> getProducts() {
        List<Product> products = productRepository.findAll();

        List<Map<String, Object>> result = products.stream()
                .map(product -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", product.getId());
                    map.put("name", product.getName());
                    map.put("sku", product.getSku());
                    map.put("price", product.getPrice());

                    inventoryRepository.findByProductId(product.getId())
                            .ifPresent(inv -> {
                                map.put("stockQuantity", inv.getQuantity());
                                map.put("reservedQuantity", inv.getReservedQuantity());
                                map.put("availableQuantity", inv.getAvailableQuantity());
                            });

                    return map;
                })
                .toList();

        return ResponseEntity.ok(result);
    }

    @GetMapping("/orders")
    @Operation(summary = "Get all orders")
    public ResponseEntity<List<Order>> getOrders() {
        return ResponseEntity.ok(orderRepository.findAll());
    }

    @GetMapping("/inventory")
    @Operation(summary = "Get all inventory")
    public ResponseEntity<List<Inventory>> getInventory() {
        return ResponseEntity.ok(inventoryRepository.findAll());
    }
}
