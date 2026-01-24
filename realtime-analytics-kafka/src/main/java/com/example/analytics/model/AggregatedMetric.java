package com.example.analytics.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Represents aggregated metric data computed by Kafka Streams.
 * Contains statistical aggregations over a time window.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AggregatedMetric {

    /**
     * Name of the metric being aggregated
     */
    private String metricName;

    /**
     * Type of the metric
     */
    private MetricType type;

    /**
     * Source service (if aggregating per source) or "all" for global aggregation
     */
    private String source;

    /**
     * Number of data points in this aggregation window
     */
    private Long count;

    /**
     * Sum of all values in this window
     */
    private Double sum;

    /**
     * Average value in this window
     */
    private Double avg;

    /**
     * Minimum value in this window
     */
    private Double min;

    /**
     * Maximum value in this window
     */
    private Double max;

    /**
     * Start of the aggregation window
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant windowStart;

    /**
     * End of the aggregation window
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant windowEnd;
}
