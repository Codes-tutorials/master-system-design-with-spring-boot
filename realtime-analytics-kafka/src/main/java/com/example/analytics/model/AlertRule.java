package com.example.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Configuration for an alert rule that defines when alerts should be triggered.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertRule {

    /**
     * Unique name for this rule
     */
    private String name;

    /**
     * Name of the metric to monitor
     */
    private String metricName;

    /**
     * Type of metric to monitor
     */
    private MetricType metricType;

    /**
     * Comparison operator
     */
    private Operator operator;

    /**
     * Threshold value for triggering the alert
     */
    private Double threshold;

    /**
     * Severity of alerts triggered by this rule
     */
    private Severity severity;

    /**
     * Whether this rule is enabled
     */
    @Builder.Default
    private Boolean enabled = true;

    /**
     * Evaluate whether the given value triggers this alert rule.
     */
    public boolean evaluate(Double value) {
        if (!enabled || value == null) {
            return false;
        }

        return switch (operator) {
            case GREATER_THAN -> value > threshold;
            case GREATER_THAN_OR_EQUAL -> value >= threshold;
            case LESS_THAN -> value < threshold;
            case LESS_THAN_OR_EQUAL -> value <= threshold;
            case EQUAL -> value.equals(threshold);
            case NOT_EQUAL -> !value.equals(threshold);
        };
    }

    /**
     * Generate a human-readable message for an alert.
     */
    public String generateMessage(Double actualValue, String source) {
        String operatorSymbol = switch (operator) {
            case GREATER_THAN -> ">";
            case GREATER_THAN_OR_EQUAL -> ">=";
            case LESS_THAN -> "<";
            case LESS_THAN_OR_EQUAL -> "<=";
            case EQUAL -> "==";
            case NOT_EQUAL -> "!=";
        };

        return String.format("[%s] %s: %s %s %s (actual: %.2f, threshold: %.2f) from %s",
                severity, name, metricName, operatorSymbol, threshold, actualValue, threshold, source);
    }
}
