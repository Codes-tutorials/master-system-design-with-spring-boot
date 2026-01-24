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
import java.util.List;
import java.util.Map;

/**
 * Slack notification service for sending alerts via incoming webhooks.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SlackNotificationService implements NotificationService {

    private final AlertingProperties alertingProperties;
    private final WebClient.Builder webClientBuilder;

    @Override
    public void sendAlert(Alert alert) {
        if (!isEnabled()) {
            log.debug("Slack notifications are disabled");
            return;
        }

        AlertingProperties.SlackConfig config = alertingProperties.getSlack();

        Map<String, Object> payload = buildSlackPayload(alert, config);

        log.info("Sending alert to Slack: {}", alert.getMessage());

        webClientBuilder.build()
                .post()
                .uri(config.getWebhookUrl())
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(String.class)
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(1)))
                .doOnSuccess(response -> log.info("Slack notification sent successfully"))
                .doOnError(error -> log.error("Failed to send Slack notification", error))
                .subscribe();
    }

    @Override
    public boolean isEnabled() {
        AlertingProperties.SlackConfig config = alertingProperties.getSlack();
        return config.isEnabled() &&
                config.getWebhookUrl() != null &&
                !config.getWebhookUrl().isBlank();
    }

    private Map<String, Object> buildSlackPayload(Alert alert, AlertingProperties.SlackConfig config) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("channel", config.getChannel());
        payload.put("username", config.getUsername());
        payload.put("icon_emoji", getEmojiForSeverity(alert.getSeverity()));

        // Build rich attachment
        Map<String, Object> attachment = new HashMap<>();
        attachment.put("color", getColorForSeverity(alert.getSeverity()));
        attachment.put("title", String.format("🚨 %s Alert: %s", alert.getSeverity(), alert.getRuleName()));
        attachment.put("text", alert.getMessage());
        attachment.put("fields", List.of(
                Map.of("title", "Metric", "value", alert.getMetricName(), "short", true),
                Map.of("title", "Source", "value", alert.getSource(), "short", true),
                Map.of("title", "Actual Value", "value", String.format("%.2f", alert.getActualValue()), "short", true),
                Map.of("title", "Threshold", "value", String.format("%.2f", alert.getThreshold()), "short", true)));
        attachment.put("footer", "Real-Time Analytics");
        attachment.put("ts", alert.getTriggeredAt().getEpochSecond());

        payload.put("attachments", List.of(attachment));
        return payload;
    }

    private String getColorForSeverity(Severity severity) {
        return switch (severity) {
            case CRITICAL -> "#FF0000";
            case WARNING -> "#FFA500";
            case INFO -> "#36A64F";
        };
    }

    private String getEmojiForSeverity(Severity severity) {
        return switch (severity) {
            case CRITICAL -> ":rotating_light:";
            case WARNING -> ":warning:";
            case INFO -> ":information_source:";
        };
    }
}
