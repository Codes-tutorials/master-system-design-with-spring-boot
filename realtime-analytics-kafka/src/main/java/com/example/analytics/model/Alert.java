package com.example.analytics.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents an alert triggered when a metric threshold is crossed.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Alert {

    /**
     * Unique identifier for this alert
     */
    @Builder.Default
    private String id = UUID.randomUUID().toString();

    /**
     * Name of the alert rule that triggered this alert
     */
    private String ruleName;

    /**
     * Severity level of the alert
     */
    private Severity severity;

    /**
     * Name of the metric that triggered the alert
     */
    private String metricName;

    /**
     * Type of the metric
     */
    private MetricType metricType;

    /**
     * Source service that generated the metric
     */
    private String source;

    /**
     * The threshold value that was configured
     */
    private Double threshold;

    /**
     * The actual value that triggered the alert
     */
    private Double actualValue;

    /**
     * The operator used for comparison
     */
    private Operator operator;

    /**
     * Human-readable alert message
     */
    private String message;

    /**
     * Timestamp when the alert was triggered
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    @Builder.Default
    private Instant triggeredAt = Instant.now();

    /**
     * Whether the alert has been acknowledged
     */
    @Builder.Default
    private Boolean acknowledged = false;
}
