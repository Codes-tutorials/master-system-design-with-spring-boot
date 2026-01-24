package com.example.football.service;

import com.example.football.model.MatchEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchSimulator {

    private final KafkaProducerService producerService;
    private final Random random = new Random();
    
    private String matchId = UUID.randomUUID().toString();

    public String getCurrentMatchId() {
        return matchId;
    }

    private AtomicInteger minute = new AtomicInteger(0);
    private boolean isMatchRunning = true;
    private String homeTeam = "Real Madrid";
    private String awayTeam = "Barcelona";

    @Scheduled(fixedRate = 2000) // Simulating faster time: 2 seconds = 1 minute
    public void simulateMatch() {
        if (!isMatchRunning) {
            return;
        }

        int currentMinute = minute.incrementAndGet();

        if (currentMinute == 1) {
            sendEvent("START", "Match Started", null, null);
        }

        if (currentMinute > 90) {
            sendEvent("END", "Match Ended", null, null);
            isMatchRunning = false;
            return;
        }

        // Random events
        if (random.nextDouble() < 0.05) { // 5% chance of goal
            String scoringTeam = random.nextBoolean() ? homeTeam : awayTeam;
            sendEvent("GOAL", "Goal scored by " + scoringTeam + "!", scoringTeam, "Player " + random.nextInt(11));
        } else if (random.nextDouble() < 0.03) { // 3% chance of card
            String cardTeam = random.nextBoolean() ? homeTeam : awayTeam;
            String cardType = random.nextBoolean() ? "Yellow Card" : "Red Card";
            sendEvent("CARD", cardType + " for " + cardTeam, cardTeam, "Player " + random.nextInt(11));
        } else {
            // Periodic update just to keep stream alive
             sendEvent("UPDATE", "Match in progress...", null, null);
        }
    }

    private void sendEvent(String type, String description, String team, String player) {
        MatchEvent event = MatchEvent.builder()
                .matchId(matchId)
                .type(type)
                .description(description)
                .team(team)
                .player(player)
                .minute(String.valueOf(minute.get()))
                .timestamp(System.currentTimeMillis())
                .build();
        
        producerService.sendEvent(event);
    }
}
