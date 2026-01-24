package com.example.eventbus.consumer;

import com.example.eventbus.event.OrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumer for the Dead Letter Queue (DLQ).
 * 
 * When messages fail processing in the main consumer (e.g., InventoryServiceConsumer)
 * after all retries, they are sent to the DLT (order-events.DLT).
 * 
 * This consumer listens to that topic to handle the failed messages
 * (e.g., logging them, sending alerts, or storing them in a "failed_orders" table).
 */
@Component
public class DeadLetterQueueConsumer {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterQueueConsumer.class);

    @KafkaListener(topics = "${app.order.topic}.DLT", groupId = "dlq-processor")
    public void onDeadLetterEvent(Object event) {
        log.warn("DLQ Consumer: Received failed message from DLT: {}", event);
        // In a real app, you would save this to a DB or send a Slack alert.
    }
}
