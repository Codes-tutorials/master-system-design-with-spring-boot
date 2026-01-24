package com.example.activity.controller;

import com.example.activity.api.ActivityEventRequest;
import com.example.activity.model.ActivityEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private static final Logger log = LoggerFactory.getLogger(ActivityController.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String activityTopic;

    public ActivityController(KafkaTemplate<String, Object> kafkaTemplate,
                              @Value("${app.activity.topic}") String activityTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.activityTopic = activityTopic;
    }

    @PostMapping
    public ResponseEntity<Void> track(@Validated @RequestBody ActivityEventRequest request) {
        ActivityEvent event = new ActivityEvent();
        event.setUserId(request.getUserId());
        event.setSessionId(request.getSessionId());
        event.setEventType(request.getEventType());
        event.setPage(request.getPage());
        event.setReferrer(request.getReferrer());
        event.setDevice(request.getDevice());
        event.setEventTime(request.getEventTime() != null ? request.getEventTime() : Instant.now());
        event.setMetadata(request.getMetadata());

        String key = event.getUserId();

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(activityTopic, key, event);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send activity event for user {}", event.getUserId(), ex);
            } else if (result != null) {
                RecordMetadata metadata = result.getRecordMetadata();
                log.debug("Sent activity event to topic {}, partition {}, offset {}",
                        metadata.topic(), metadata.partition(), metadata.offset());
            }
        });

        return ResponseEntity.accepted().build();
    }
}
