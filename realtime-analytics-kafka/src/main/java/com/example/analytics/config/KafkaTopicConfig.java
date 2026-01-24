package com.example.analytics.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Kafka topic configuration.
 * Creates required topics on application startup.
 */
@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.metrics-raw}")
    private String metricsRawTopic;

    @Value("${app.kafka.topics.metrics-aggregated}")
    private String metricsAggregatedTopic;

    @Value("${app.kafka.topics.alerts}")
    private String alertsTopic;

    @Value("${app.kafka.partitions}")
    private int partitions;

    @Value("${app.kafka.replication-factor}")
    private int replicationFactor;

    @Bean
    public NewTopic metricsRawTopic() {
        return TopicBuilder.name(metricsRawTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic metricsAggregatedTopic() {
        return TopicBuilder.name(metricsAggregatedTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic alertsTopic() {
        return TopicBuilder.name(alertsTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }
}
