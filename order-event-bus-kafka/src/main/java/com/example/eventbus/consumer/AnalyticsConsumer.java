package com.example.eventbus.consumer;

import com.example.eventbus.analytics.OrderAnalyticsService;
import com.example.eventbus.event.OrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AnalyticsConsumer {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsConsumer.class);

    private final OrderAnalyticsService analyticsService;

    public AnalyticsConsumer(OrderAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @KafkaListener(topics = "${app.order.topic}", groupId = "analytics-service")
    public void onOrderEvent(OrderEvent event) {
        analyticsService.record(event);
        log.debug("AnalyticsConsumer: recorded event {} for order {}", event.getType(), event.getOrderId());
    }
}

