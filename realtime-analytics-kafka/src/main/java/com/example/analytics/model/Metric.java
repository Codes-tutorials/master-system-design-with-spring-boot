package com.example.analytics.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Represents a single metric data point pushed by applications.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Metric {

    /**
     * Unique name/identifier for the metric (e.g., "api.orders.latency")
     */
    @NotBlank(message = "Metric name is required")
    private String name;

    /**
     * Type of the metric
     */
    @NotNull(message = "Metric type is required")
    private MetricType type;

    /**
     * The metric value
     */
    @NotNull(message = "Metric value is required")
    private Double value;

    /**
     * Unit of measurement (e.g., "ms", "percent", "count")
     */
    private String unit;

    /**
     * Source application/service that generated this metric
     */
    @NotBlank(message = "Source is required")
    private String source;

    /**
     * Additional tags/labels for the metric (e.g., {"environment": "prod",
     * "region": "us-east"})
     */
    private Map<String, String> tags;

    /**
     * Timestamp when the metric was recorded
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    @Builder.Default
    private Instant timestamp = Instant.now();
}
