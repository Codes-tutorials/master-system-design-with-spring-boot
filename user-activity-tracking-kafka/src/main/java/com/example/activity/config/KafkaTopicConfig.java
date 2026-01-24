package com.example.activity.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.activity.topic}")
    private String activityTopic;

    @Bean
    public NewTopic activityTopic() {
        return new NewTopic(activityTopic, 3, (short) 1);
    }
}

