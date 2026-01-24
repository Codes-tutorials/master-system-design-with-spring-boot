package com.example.analytics.model;

/**
 * Types of metrics that can be collected and monitored.
 */
public enum MetricType {
    /**
     * Response time/latency metrics (e.g., API response time)
     */
    LATENCY,

    /**
     * Error rate metrics (e.g., percentage of failed requests)
     */
    ERROR_RATE,

    /**
     * CPU utilization metrics
     */
    CPU_USAGE,

    /**
     * Memory utilization metrics
     */
    MEMORY_USAGE,

    /**
     * Custom business KPIs (e.g., orders per minute, revenue)
     */
    BUSINESS_KPI
}
