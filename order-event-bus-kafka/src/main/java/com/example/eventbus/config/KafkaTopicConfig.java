package com.example.eventbus.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.order.topic}")
    private String orderTopic;

    @Bean
    public NewTopic orderEventsTopic() {
        return new NewTopic(orderTopic, 3, (short) 1);
    }

    @Bean
    public NewTopic orderEventsDlt() {
        // Dead Letter Topic: usually has same partitions as original to maintain ordering if needed
        return new NewTopic(orderTopic + ".DLT", 3, (short) 1);
    }
}

