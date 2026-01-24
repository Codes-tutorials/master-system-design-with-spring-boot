package com.example.eventbus.consumer;

import com.example.eventbus.event.OrderEvent;
import com.example.eventbus.event.OrderEventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class EmailServiceConsumer {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceConsumer.class);

    @KafkaListener(topics = "${app.order.topic}", groupId = "email-service")
    public void onOrderEvent(OrderEvent event, @Header(name = "eventType", required = false) String eventType) {
        OrderEventType type = event.getType();
        if (type == null && eventType != null) {
            try {
                type = OrderEventType.valueOf(eventType);
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (type == OrderEventType.ORDER_CREATED) {
            log.info("EmailService: sending order confirmation email for order {}", event.getOrderId());
        } else if (type == OrderEventType.PAYMENT_SUCCEEDED) {
            log.info("EmailService: sending payment success email for order {}", event.getOrderId());
        }
    }
}

