package com.example.football.controller;

import com.example.football.model.MatchState;
import com.example.football.service.MatchSimulator;
import com.example.football.service.MatchStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchStateService matchStateService;
    private final MatchSimulator matchSimulator;

    @GetMapping("/current")
    public ResponseEntity<Map<String, String>> getCurrentMatchId() {
        return ResponseEntity.ok(Map.of("matchId", matchSimulator.getCurrentMatchId()));
    }

    @GetMapping("/{matchId}")
    public ResponseEntity<MatchState> getMatchState(@PathVariable String matchId) {
        return matchStateService.getMatchState(matchId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
