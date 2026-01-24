package com.example.football.service;

import com.example.football.model.MatchEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final SseService sseService;
    private final MatchStateService matchStateService;

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(MatchEvent event) {
        log.info("Consumed event: {}", event);
        
        // Update Redis state
        matchStateService.updateState(event);
        
        // Push to clients
        sseService.sendToAll(event);
    }
}
