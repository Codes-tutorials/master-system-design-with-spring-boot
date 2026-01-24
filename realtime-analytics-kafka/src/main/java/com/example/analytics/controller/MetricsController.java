package com.example.analytics.controller;

import com.example.analytics.model.Metric;
import com.example.analytics.service.MetricsProducerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API for ingesting metrics from applications.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/metrics")
@RequiredArgsConstructor
@Tag(name = "Metrics", description = "Metrics ingestion API")
public class MetricsController {

    private final MetricsProducerService metricsProducerService;

    @PostMapping
    @Operation(summary = "Ingest a single metric", description = "Pushes a single metric to Kafka for processing")
    @ApiResponse(responseCode = "202", description = "Metric accepted for processing")
    public ResponseEntity<Map<String, String>> ingestMetric(@Valid @RequestBody Metric metric) {
        log.info("Received metric: {} = {} from {}", metric.getName(), metric.getValue(), metric.getSource());

        metricsProducerService.sendMetric(metric);

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(Map.of(
                        "status", "accepted",
                        "message", "Metric queued for processing"));
    }

    @PostMapping("/batch")
    @Operation(summary = "Ingest batch of metrics", description = "Pushes multiple metrics to Kafka for processing")
    @ApiResponse(responseCode = "202", description = "Metrics accepted for processing")
    public ResponseEntity<Map<String, Object>> ingestMetricsBatch(@Valid @RequestBody List<Metric> metrics) {
        log.info("Received batch of {} metrics", metrics.size());

        metricsProducerService.sendMetrics(metrics);

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(Map.of(
                        "status", "accepted",
                        "count", metrics.size(),
                        "message", "Metrics queued for processing"));
    }

    @GetMapping("/health")
    @Operation(summary = "Check metrics endpoint health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}
