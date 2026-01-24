package com.example.utility.controller;

import com.example.utility.model.PagedResponse;
import com.example.utility.model.Product;
import com.example.utility.service.ProductDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * =====================================================
 * APPROACH 1: SIMPLE LIST RESPONSE
 * =====================================================
 * 
 * Returns all data at once in a single response.
 * 
 * Pros:
 * - Simple to implement
 * - Easy for clients to consume
 * 
 * Cons:
 * - High memory usage for large datasets
 * - Long response times
 * - Risk of timeout for very large datasets
 * 
 * Best for: Small to medium datasets (< 1000 items)
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/simple")
@RequiredArgsConstructor
@Tag(name = "1. Simple List", description = "Return all data at once")
public class SimpleListController {

    private final ProductDataService productDataService;

    /**
     * Get all products at once.
     * 
     * Example: GET /api/v1/simple/products?count=200
     */
    @GetMapping("/products")
    @Operation(summary = "Get products (simple list)", description = "Returns all products at once. Good for small datasets. "
            +
            "For 200+ items, consider pagination or streaming.")
    public ResponseEntity<List<Product>> getProducts(
            @Parameter(description = "Number of products to generate", example = "200") @RequestParam(defaultValue = "200") int count) {

        log.info("Generating {} products (simple list)", count);
        long start = System.currentTimeMillis();

        List<Product> products = productDataService.generateProducts(count);

        log.info("Generated {} products in {}ms", count, System.currentTimeMillis() - start);
        return ResponseEntity.ok(products);
    }
}
