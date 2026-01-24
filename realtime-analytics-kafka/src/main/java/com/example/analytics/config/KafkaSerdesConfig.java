package com.example.analytics.config;

import com.example.analytics.model.AggregatedMetric;
import com.example.analytics.model.Alert;
import com.example.analytics.model.Metric;
import com.example.analytics.model.MetricAggregation;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

/**
 * Custom Serdes configuration for Kafka Streams.
 */
@Configuration
public class KafkaSerdesConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

    @Bean
    public Serde<Metric> metricSerde(ObjectMapper objectMapper) {
        JsonSerializer<Metric> serializer = new JsonSerializer<>(objectMapper);
        JsonDeserializer<Metric> deserializer = new JsonDeserializer<>(Metric.class, objectMapper);
        deserializer.addTrustedPackages("com.example.analytics.model");
        return Serdes.serdeFrom(serializer, deserializer);
    }

    @Bean
    public Serde<MetricAggregation> metricAggregationSerde(ObjectMapper objectMapper) {
        JsonSerializer<MetricAggregation> serializer = new JsonSerializer<>(objectMapper);
        JsonDeserializer<MetricAggregation> deserializer = new JsonDeserializer<>(MetricAggregation.class,
                objectMapper);
        deserializer.addTrustedPackages("com.example.analytics.model");
        return Serdes.serdeFrom(serializer, deserializer);
    }

    @Bean
    public Serde<AggregatedMetric> aggregatedMetricSerde(ObjectMapper objectMapper) {
        JsonSerializer<AggregatedMetric> serializer = new JsonSerializer<>(objectMapper);
        JsonDeserializer<AggregatedMetric> deserializer = new JsonDeserializer<>(AggregatedMetric.class, objectMapper);
        deserializer.addTrustedPackages("com.example.analytics.model");
        return Serdes.serdeFrom(serializer, deserializer);
    }

    @Bean
    public Serde<Alert> alertSerde(ObjectMapper objectMapper) {
        JsonSerializer<Alert> serializer = new JsonSerializer<>(objectMapper);
        JsonDeserializer<Alert> deserializer = new JsonDeserializer<>(Alert.class, objectMapper);
        deserializer.addTrustedPackages("com.example.analytics.model");
        return Serdes.serdeFrom(serializer, deserializer);
    }
}
