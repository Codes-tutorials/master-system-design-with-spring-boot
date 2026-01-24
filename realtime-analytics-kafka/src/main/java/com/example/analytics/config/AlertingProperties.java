package com.example.analytics.config;

import com.example.analytics.model.AlertRule;
import com.example.analytics.model.MetricType;
import com.example.analytics.model.Operator;
import com.example.analytics.model.Severity;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties for alerting system.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "alerting")
public class AlertingProperties {

    private boolean enabled = true;
    private List<RuleConfig> rules = new ArrayList<>();
    private SlackConfig slack = new SlackConfig();
    private PagerDutyConfig pagerduty = new PagerDutyConfig();

    @Data
    public static class RuleConfig {
        private String name;
        private String metricName;
        private MetricType metricType;
        private Operator operator;
        private Double threshold;
        private Severity severity;
        private boolean enabled = true;

        public AlertRule toAlertRule() {
            return AlertRule.builder()
                    .name(name)
                    .metricName(metricName)
                    .metricType(metricType)
                    .operator(operator)
                    .threshold(threshold)
                    .severity(severity)
                    .enabled(enabled)
                    .build();
        }
    }

    @Data
    public static class SlackConfig {
        private boolean enabled = false;
        private String webhookUrl;
        private String channel = "#alerts";
        private String username = "Analytics Bot";
    }

    @Data
    public static class PagerDutyConfig {
        private boolean enabled = false;
        private String routingKey;
        private String apiUrl = "https://events.pagerduty.com/v2/enqueue";
    }

    public List<AlertRule> getAlertRules() {
        return rules.stream()
                .map(RuleConfig::toAlertRule)
                .toList();
    }
}
