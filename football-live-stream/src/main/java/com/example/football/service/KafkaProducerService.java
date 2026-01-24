package com.example.football.service;

import com.example.football.model.MatchEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, MatchEvent> kafkaTemplate;

    @Value("${app.kafka.topic}")
    private String topic;

    public void sendEvent(MatchEvent event) {
        log.info("Sending event: {}", event);
        kafkaTemplate.send(topic, event.getMatchId(), event);
    }
}
