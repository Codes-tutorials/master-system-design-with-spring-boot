package com.example.analytics;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Real-Time Analytics and Monitoring Application.
 * 
 * Features:
 * - Metrics ingestion via REST API
 * - Real-time aggregation using Kafka Streams (1-minute windows)
 * - Threshold-based alerting with Slack and PagerDuty integration
 * - Prometheus metrics for observability
 */
@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties
public class RealtimeAnalyticsApplication {

    public static void main(String[] args) {
        SpringApplication.run(RealtimeAnalyticsApplication.class, args);
    }
}
