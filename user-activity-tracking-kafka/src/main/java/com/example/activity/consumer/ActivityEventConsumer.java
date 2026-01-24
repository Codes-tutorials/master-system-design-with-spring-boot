package com.example.activity.consumer;

import com.example.activity.analytics.ActivityAnalyticsService;
import com.example.activity.model.ActivityEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ActivityEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ActivityEventConsumer.class);

    private final ActivityAnalyticsService analyticsService;

    public ActivityEventConsumer(ActivityAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @KafkaListener(topics = "${app.activity.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void onActivityEvent(ActivityEvent event) {
        log.info("Consumed activity event userId={}, eventType={}, page={}",
                event.getUserId(), event.getEventType(), event.getPage());
        analyticsService.record(event);
    }
}

