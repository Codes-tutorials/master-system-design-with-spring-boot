package com.example.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Intermediate aggregation state used by Kafka Streams.
 * Tracks running totals for computing aggregations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricAggregation {

    private String metricName;
    private MetricType type;
    private String source;

    @Builder.Default
    private Long count = 0L;

    @Builder.Default
    private Double sum = 0.0;

    @Builder.Default
    private Double min = Double.MAX_VALUE;

    @Builder.Default
    private Double max = Double.MIN_VALUE;

    /**
     * Update aggregation with a new metric value.
     */
    public MetricAggregation add(Metric metric) {
        this.metricName = metric.getName();
        this.type = metric.getType();
        this.source = metric.getSource();
        this.count++;
        this.sum += metric.getValue();
        this.min = Math.min(this.min, metric.getValue());
        this.max = Math.max(this.max, metric.getValue());
        return this;
    }

    /**
     * Calculate average from current state.
     */
    public Double getAvg() {
        return count > 0 ? sum / count : 0.0;
    }
}
