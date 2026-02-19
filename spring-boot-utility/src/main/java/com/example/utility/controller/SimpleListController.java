package com.example.utility.controller;

import com.example.utility.model.Product;
import com.example.utility.service.ProductDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
@RestController
@RequestMapping("/api/v1/simple")
@Tag(name = "1. Simple List", description = "Return all data at once")
public class SimpleListController {

    private static final Logger log = LoggerFactory.getLogger(SimpleListController.class);

    private final ProductDataService productDataService;

    public SimpleListController(ProductDataService productDataService) {
        this.productDataService = productDataService;
    }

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
