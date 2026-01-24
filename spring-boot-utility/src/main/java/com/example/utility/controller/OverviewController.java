package com.example.utility.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * API documentation and comparison of all approaches.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "0. Overview", description = "Compare all approaches")
public class OverviewController {

    @GetMapping
    @Operation(summary = "Overview of all approaches for sending 200+ items")
    public ResponseEntity<Map<String, Object>> getOverview() {
        return ResponseEntity.ok(Map.of(
                "title", "Approaches for Sending 200+ Items from API",
                "approaches", List.of(
                        Map.of(
                                "name", "1. Simple List",
                                "endpoint", "GET /api/v1/simple/products?count=200",
                                "description", "Returns all data at once in a JSON array",
                                "pros", List.of("Simple to implement", "Easy for clients"),
                                "cons", List.of("High memory usage", "Long response times"),
                                "bestFor", "Small to medium datasets (< 1000 items)"),
                        Map.of(
                                "name", "2. Pagination",
                                "endpoint", "GET /api/v1/paginated/products?page=0&size=20&total=200",
                                "description", "Returns data in pages with navigation info",
                                "pros", List.of("Controlled memory", "Fast per-page"),
                                "cons", List.of("Multiple requests needed"),
                                "bestFor", "UI lists, tables, any paginated display"),
                        Map.of(
                                "name", "3. Streaming",
                                "endpoints", Map.of(
                                        "JSON", "GET /api/v1/streaming/products?count=500",
                                        "NDJSON", "GET /api/v1/streaming/products/ndjson?count=500",
                                        "CSV", "GET /api/v1/streaming/products/csv?count=500"),
                                "description", "Streams data progressively as it's generated",
                                "pros", List.of("Low memory", "Progressive delivery"),
                                "cons", List.of("Complex error handling"),
                                "bestFor", "Large exports, file downloads"),
                        Map.of(
                                "name", "4. Reactive Flux",
                                "endpoints", Map.of(
                                        "Flux", "GET /api/v1/reactive/products?count=500",
                                        "SSE", "GET /api/v1/reactive/products/sse?count=200",
                                        "Infinite", "GET /api/v1/reactive/products/infinite"),
                                "description", "Reactive streaming with backpressure support",
                                "pros", List.of("Backpressure", "Non-blocking", "SSE support"),
                                "cons", List.of("Requires reactive knowledge"),
                                "bestFor", "Real-time updates, high-throughput systems")),
                "recommendation", Map.of(
                        "under1000Items", "Simple List or Pagination",
                        "over1000Items", "Pagination or Streaming",
                        "realTimeUpdates", "Reactive Flux with SSE",
                        "fileExports", "Streaming (CSV/NDJSON)"),
                "swaggerUI", "/swagger-ui.html"));
    }
}
