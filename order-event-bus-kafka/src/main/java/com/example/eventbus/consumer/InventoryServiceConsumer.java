package com.example.eventbus.consumer;

import com.example.eventbus.event.OrderEvent;
import com.example.eventbus.event.OrderEventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class InventoryServiceConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventoryServiceConsumer.class);

    @KafkaListener(topics = "${app.order.topic}", groupId = "inventory-service")
    public void onOrderEvent(OrderEvent event, @Header(name = "eventType", required = false) String eventType) {
        // SIMULATE FAILURE: specific order ID triggers an exception
        if (event.getOrderId() != null && event.getOrderId().startsWith("FAIL")) {
            log.error("InventoryService: Encountered poison pill order {}. Throwing exception to trigger retry/DLQ.", event.getOrderId());
            throw new RuntimeException("Simulated failure for DLQ testing");
        }

        OrderEventType type = event.getType();
        if (type == null && eventType != null) {
            try {
                type = OrderEventType.valueOf(eventType);
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (type == OrderEventType.ORDER_CREATED) {
            log.info("InventoryService: reserving inventory for order {}", event.getOrderId());
        } else if (type == OrderEventType.INVENTORY_RESERVED) {
            log.info("InventoryService: inventory reserved for order {}", event.getOrderId());
        }
    }
}

