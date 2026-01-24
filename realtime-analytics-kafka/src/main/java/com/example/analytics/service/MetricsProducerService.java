package com.example.analytics.service;

import com.example.analytics.model.Metric;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Service for publishing metrics to Kafka.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsProducerService {

    private final KafkaTemplate<String, Metric> kafkaTemplate;

    @Value("${app.kafka.topics.metrics-raw}")
    private String metricsRawTopic;

    /**
     * Send a single metric to Kafka.
     */
    public CompletableFuture<SendResult<String, Metric>> sendMetric(Metric metric) {
        if (metric.getTimestamp() == null) {
            metric.setTimestamp(Instant.now());
        }

        String key = metric.getSource() + ":" + metric.getName();

        log.debug("Sending metric to Kafka: {} -> {}", key, metric);

        return kafkaTemplate.send(metricsRawTopic, key, metric)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send metric: {}", metric, ex);
                    } else {
                        log.debug("Metric sent successfully: partition={}, offset={}",
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }

    /**
     * Send a batch of metrics to Kafka.
     */
    public List<CompletableFuture<SendResult<String, Metric>>> sendMetrics(List<Metric> metrics) {
        log.info("Sending batch of {} metrics to Kafka", metrics.size());
        return metrics.stream()
                .map(this::sendMetric)
                .toList();
    }
}
