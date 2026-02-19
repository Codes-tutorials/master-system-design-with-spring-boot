package com.example.utility.controller;

import com.example.utility.model.PagedResponse;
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
 * APPROACH 2: PAGINATION
 * =====================================================
 * 
 * Returns data in pages (e.g., 20 items per page).
 * Client requests specific pages.
 * 
 * Pros:
 * - Controlled memory usage
 * - Fast response times per page
 * - Client can navigate through data
 * 
 * Cons:
 * - Multiple requests needed for all data
 * - Need to handle page state on client
 * 
 * Best for: UI lists, tables, any paginated display
 */
@RestController
@RequestMapping("/api/v1/paginated")
@Tag(name = "2. Pagination", description = "Return data in pages")
public class PaginatedController {

    private static final Logger log = LoggerFactory.getLogger(PaginatedController.class);

    private final ProductDataService productDataService;

    public PaginatedController(ProductDataService productDataService) {
        this.productDataService = productDataService;
    }

    /**
     * Get products with pagination.
     * 
     * Example: GET /api/v1/paginated/products?page=0&size=20&total=200
     */
    @GetMapping("/products")
    @Operation(summary = "Get products (paginated)", description = "Returns products in pages. Recommended for large datasets. "
            +
            "Use page and size parameters to navigate.")
    public ResponseEntity<PagedResponse<Product>> getProducts(
            @Parameter(description = "Page number (0-indexed)", example = "0") @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size", example = "20") @RequestParam(defaultValue = "20") int size,

            @Parameter(description = "Total products available (simulated)", example = "200") @RequestParam(defaultValue = "200") int total) {

        log.info("Getting page {} with size {} from {} total products", page, size, total);

        // Calculate pagination
        int start = page * size;
        int end = Math.min(start + size, total);
        int totalPages = (int) Math.ceil((double) total / size);

        // Generate only the products for this page
        List<Product> products = productDataService.generateProducts(total)
                .subList(Math.min(start, total), Math.min(end, total));

        PagedResponse<Product> response = PagedResponse.<Product>builder()
                .data(products)
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .hasNext(page < totalPages - 1)
                .hasPrevious(page > 0)
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * Get all pages at once (for batch processing).
     * Returns metadata about available pages.
     */
    @GetMapping("/products/info")
    @Operation(summary = "Get pagination info")
    public ResponseEntity<?> getPageInfo(
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "200") int total) {

        int totalPages = (int) Math.ceil((double) total / size);

        return ResponseEntity.ok(java.util.Map.of(
                "totalElements", total,
                "pageSize", size,
                "totalPages", totalPages,
                "pages", java.util.stream.IntStream.range(0, totalPages)
                        .mapToObj(i -> String.format("/api/v1/paginated/products?page=%d&size=%d&total=%d", i, size, total))
                        .collect(java.util.stream.Collectors.toList())));
    }
}
