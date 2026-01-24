package com.example.analytics.notification;

import com.example.analytics.config.AlertingProperties;
import com.example.analytics.model.Alert;
import com.example.analytics.model.Severity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * PagerDuty notification service for sending alerts via Events API v2.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PagerDutyNotificationService implements NotificationService {

    private final AlertingProperties alertingProperties;
    private final WebClient.Builder webClientBuilder;

    @Override
    public void sendAlert(Alert alert) {
        if (!isEnabled()) {
            log.debug("PagerDuty notifications are disabled");
            return;
        }

        AlertingProperties.PagerDutyConfig config = alertingProperties.getPagerduty();

        Map<String, Object> payload = buildPagerDutyPayload(alert, config);

        log.info("Sending alert to PagerDuty: {}", alert.getMessage());

        webClientBuilder.build()
                .post()
                .uri(config.getApiUrl())
                .header("Content-Type", "application/json")
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(String.class)
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(1)))
                .doOnSuccess(response -> log.info("PagerDuty notification sent successfully"))
                .doOnError(error -> log.error("Failed to send PagerDuty notification", error))
                .subscribe();
    }

    @Override
    public boolean isEnabled() {
        AlertingProperties.PagerDutyConfig config = alertingProperties.getPagerduty();
        return config.isEnabled() &&
                config.getRoutingKey() != null &&
                !config.getRoutingKey().isBlank();
    }

    private Map<String, Object> buildPagerDutyPayload(Alert alert, AlertingProperties.PagerDutyConfig config) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("routing_key", config.getRoutingKey());
        payload.put("event_action", "trigger");
        payload.put("dedup_key", generateDedupKey(alert));

        // Build payload object
        Map<String, Object> payloadData = new HashMap<>();
        payloadData.put("summary", alert.getMessage());
        payloadData.put("severity", mapSeverity(alert.getSeverity()));
        payloadData.put("source", alert.getSource());
        payloadData.put("component", alert.getMetricName());
        payloadData.put("group", alert.getMetricType().name());
        payloadData.put("class", alert.getRuleName());
        payloadData.put("timestamp", alert.getTriggeredAt().toString());

        // Custom details
        Map<String, Object> customDetails = new HashMap<>();
        customDetails.put("metric_name", alert.getMetricName());
        customDetails.put("actual_value", alert.getActualValue());
        customDetails.put("threshold", alert.getThreshold());
        customDetails.put("operator", alert.getOperator().name());
        customDetails.put("alert_id", alert.getId());
        payloadData.put("custom_details", customDetails);

        payload.put("payload", payloadData);
        return payload;
    }

    private String generateDedupKey(Alert alert) {
        // Create a dedup key to prevent duplicate alerts for the same issue
        return String.format("%s-%s-%s",
                alert.getRuleName(),
                alert.getMetricName(),
                alert.getSource());
    }

    private String mapSeverity(Severity severity) {
        return switch (severity) {
            case CRITICAL -> "critical";
            case WARNING -> "warning";
            case INFO -> "info";
        };
    }
}
