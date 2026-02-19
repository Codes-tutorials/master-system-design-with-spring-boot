package com.example.utility.controller;

import com.example.utility.model.Product;
import com.example.utility.service.ProductDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.Duration;

/**
 * =====================================================
 * APPROACH 4: REACTIVE FLUX (WebFlux)
 * =====================================================
 * 
 * Uses reactive streams with backpressure support.
 * Data is emitted as a stream of events.
 * 
 * Pros:
 * - Built-in backpressure (client controls flow)
 * - Non-blocking I/O
 * - Memory efficient
 * - Supports Server-Sent Events (SSE)
 * 
 * Cons:
 * - Requires reactive programming knowledge
 * - More complex debugging
 * - Client must support reactive streams
 * 
 * Best for: Real-time updates, high-throughput systems, SSE
 */
@RestController
@RequestMapping("/api/v1/reactive")
@Tag(name = "4. Reactive Flux", description = "Reactive streaming with backpressure")
public class ReactiveController {

    private static final Logger log = LoggerFactory.getLogger(ReactiveController.class);

    private final ProductDataService productDataService;

    public ReactiveController(ProductDataService productDataService) {
        this.productDataService = productDataService;
    }

    /**
     * Stream products as reactive Flux (JSON stream).
     * 
     * Example: GET /api/v1/reactive/products?count=500
     */
    @GetMapping(value = "/products", produces = MediaType.APPLICATION_NDJSON_VALUE)
    @Operation(summary = "Stream products (Reactive Flux)", description = "Streams products using reactive Flux. " +
            "Supports backpressure - client controls the rate of data reception.")
    public Flux<Product> getProductsReactive(
            @Parameter(description = "Number of products", example = "500") @RequestParam(defaultValue = "500") int count) {

        log.info("Streaming {} products reactively", count);

        return Flux.range(1, count)
                .map(i -> productDataService.createProduct(i))
                .doOnComplete(() -> log.info("Completed reactive stream of {} products", count));
    }

    /**
     * Stream products as Server-Sent Events (SSE).
     * Ideal for real-time updates to browser clients.
     * 
     * Example: GET /api/v1/reactive/products/sse?count=200
     */
    @GetMapping(value = "/products/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream products (Server-Sent Events)", description = "Streams products as SSE for real-time browser updates. "
            +
            "Includes delay to simulate real-time data arrival.")
    public Flux<Product> getProductsSSE(
            @Parameter(description = "Number of products", example = "200") @RequestParam(defaultValue = "200") int count,

            @Parameter(description = "Delay between items (ms)", example = "100") @RequestParam(defaultValue = "100") long delayMs) {

        log.info("Streaming {} products as SSE with {}ms delay", count, delayMs);

        return Flux.range(1, count)
                .delayElements(Duration.ofMillis(delayMs))
                .map(i -> productDataService.createProduct(i))
                .doOnComplete(() -> log.info("Completed SSE stream"));
    }

    /**
     * Infinite stream with heartbeat.
     * Continuously emits products until client disconnects.
     * 
     * Example: GET /api/v1/reactive/products/infinite
     */
    @GetMapping(value = "/products/infinite", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Infinite product stream", description = "Continuously streams products until client disconnects. "
            +
            "Useful for real-time dashboards and monitoring.")
    public Flux<Product> getProductsInfinite(
            @Parameter(description = "Interval between items (ms)", example = "1000") @RequestParam(defaultValue = "1000") long intervalMs) {

        log.info("Starting infinite product stream with {}ms interval", intervalMs);

        return Flux.interval(Duration.ofMillis(intervalMs))
                .map(i -> productDataService.createProduct(i.intValue() + 1));
    }
}
