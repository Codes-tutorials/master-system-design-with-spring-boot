package com.example.eventbus.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerConfig {

    /**
     * Configures the DefaultErrorHandler with a DeadLetterPublishingRecoverer.
     * 
     * Mechanism:
     * 1. If a consumer throws an exception, Spring Kafka retries based on the BackOff policy (3 attempts, 1s interval).
     * 2. If all retries fail, the DeadLetterPublishingRecoverer catches the message.
     * 3. The recoverer publishes the failed message to a DLT (Dead Letter Topic).
     *    By default, the DLT name is: originalTopic + ".DLT" (e.g., "order-events.DLT").
     */
    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        // Recoverer that sends failed messages to the DLT
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);

        // Backoff policy: 2 retries (3 attempts total) with 1 second delay
        FixedBackOff backOff = new FixedBackOff(1000L, 2);

        return new DefaultErrorHandler(recoverer, backOff);
    }
}
