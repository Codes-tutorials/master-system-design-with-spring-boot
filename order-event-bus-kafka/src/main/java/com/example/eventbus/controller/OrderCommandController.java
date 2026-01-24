package com.example.eventbus.controller;

import com.example.eventbus.api.OrderCommandRequest;
import com.example.eventbus.event.OrderEvent;
import com.example.eventbus.event.OrderEventType;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/orders")
public class OrderCommandController {

    private static final Logger log = LoggerFactory.getLogger(OrderCommandController.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String orderTopic;

    public OrderCommandController(KafkaTemplate<String, Object> kafkaTemplate,
                                  @Value("${app.order.topic}") String orderTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.orderTopic = orderTopic;
    }

    @PostMapping
    public ResponseEntity<Void> createOrder(@Validated @RequestBody OrderCommandRequest request) {
        OrderEvent event = buildBaseEvent(request, OrderEventType.ORDER_CREATED);
        sendEvent(event);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{orderId}/payment/success")
    public ResponseEntity<Void> markPaymentSuccess(@PathVariable String orderId,
                                                   @Validated @RequestBody OrderCommandRequest request) {
        request.setOrderId(orderId);
        OrderEvent event = buildBaseEvent(request, OrderEventType.PAYMENT_SUCCEEDED);
        sendEvent(event);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{orderId}/inventory/reserved")
    public ResponseEntity<Void> inventoryReserved(@PathVariable String orderId,
                                                  @Validated @RequestBody OrderCommandRequest request) {
        request.setOrderId(orderId);
        OrderEvent event = buildBaseEvent(request, OrderEventType.INVENTORY_RESERVED);
        sendEvent(event);
        return ResponseEntity.accepted().build();
    }

    private OrderEvent buildBaseEvent(OrderCommandRequest request, OrderEventType type) {
        OrderEvent event = new OrderEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setType(type);
        event.setOrderId(request.getOrderId());
        event.setUserId(request.getUserId());
        event.setAmount(request.getAmount());
        event.setCreatedAt(Instant.now());
        event.setPayload(request.getMetadata());
        return event;
    }

    private void sendEvent(OrderEvent event) {
        String key = event.getOrderId();

        var message = MessageBuilder.withPayload(event)
                .setHeader(KafkaHeaders.TOPIC, orderTopic)
                .setHeader(KafkaHeaders.KEY, key)
                .setHeader("eventType", event.getType().name())
                .build();

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(message);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send event {} for order {}", event.getType(), event.getOrderId(), ex);
            } else if (result != null) {
                RecordMetadata metadata = result.getRecordMetadata();
                log.info("Sent event {} for order {} to topic {}, partition {}, offset {}",
                        event.getType(), event.getOrderId(), metadata.topic(), metadata.partition(), metadata.offset());
            }
        });
    }
}
