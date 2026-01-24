package com.example.analytics.service;

import com.example.analytics.config.AlertingProperties;
import com.example.analytics.model.AggregatedMetric;
import com.example.analytics.model.Alert;
import com.example.analytics.model.AlertRule;
import com.example.analytics.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Service that evaluates aggregated metrics against alert rules
 * and triggers notifications when thresholds are crossed.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertEvaluatorService {

    private final AlertingProperties alertingProperties;
    private final List<NotificationService> notificationServices;
    private final KafkaTemplate<String, Alert> alertKafkaTemplate;

    // In-memory store for recent alerts (in production, use Redis or database)
    private final CopyOnWriteArrayList<Alert> recentAlerts = new CopyOnWriteArrayList<>();
    private static final int MAX_RECENT_ALERTS = 100;

    @KafkaListener(topics = "${app.kafka.topics.metrics-aggregated}", groupId = "alert-evaluator-group", containerFactory = "kafkaListenerContainerFactory")
    public void evaluateMetrics(AggregatedMetric aggregatedMetric) {
        if (!alertingProperties.isEnabled()) {
            return;
        }

        log.debug("Evaluating alert rules for metric: {}", aggregatedMetric.getMetricName());

        List<AlertRule> rules = alertingProperties.getAlertRules();

        for (AlertRule rule : rules) {
            if (!rule.getEnabled()) {
                continue;
            }

            // Check if rule matches this metric type
            if (rule.getMetricType() != null &&
                    !rule.getMetricType().equals(aggregatedMetric.getType())) {
                continue;
            }

            // Check if rule matches this metric name (if specified)
            if (rule.getMetricName() != null &&
                    !aggregatedMetric.getMetricName().contains(rule.getMetricName())) {
                continue;
            }

            // Evaluate the rule against the average value
            Double valueToEvaluate = aggregatedMetric.getAvg();

            if (rule.evaluate(valueToEvaluate)) {
                Alert alert = createAlert(rule, aggregatedMetric, valueToEvaluate);
                handleAlert(alert);
            }
        }
    }

    private Alert createAlert(AlertRule rule, AggregatedMetric metric, Double actualValue) {
        return Alert.builder()
                .ruleName(rule.getName())
                .severity(rule.getSeverity())
                .metricName(metric.getMetricName())
                .metricType(metric.getType())
                .source(metric.getSource())
                .threshold(rule.getThreshold())
                .actualValue(actualValue)
                .operator(rule.getOperator())
                .message(rule.generateMessage(actualValue, metric.getSource()))
                .build();
    }

    private void handleAlert(Alert alert) {
        log.warn("Alert triggered: {}", alert.getMessage());

        // Store alert
        storeAlert(alert);

        // Publish to Kafka alerts topic
        try {
            alertKafkaTemplate.send("alerts", alert.getId(), alert);
        } catch (Exception e) {
            log.error("Failed to publish alert to Kafka", e);
        }

        // Send notifications
        for (NotificationService notificationService : notificationServices) {
            try {
                notificationService.sendAlert(alert);
            } catch (Exception e) {
                log.error("Failed to send notification via {}",
                        notificationService.getClass().getSimpleName(), e);
            }
        }
    }

    private void storeAlert(Alert alert) {
        recentAlerts.add(0, alert);
        while (recentAlerts.size() > MAX_RECENT_ALERTS) {
            recentAlerts.remove(recentAlerts.size() - 1);
        }
    }

    public List<Alert> getRecentAlerts() {
        return List.copyOf(recentAlerts);
    }

    public List<AlertRule> getAlertRules() {
        return alertingProperties.getAlertRules();
    }
}
