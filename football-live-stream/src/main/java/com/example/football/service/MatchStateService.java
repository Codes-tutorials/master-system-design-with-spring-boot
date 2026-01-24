package com.example.football.service;

import com.example.football.model.MatchEvent;
import com.example.football.model.MatchState;
import com.example.football.repository.MatchStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchStateService {

    private final MatchStateRepository repository;

    public void updateState(MatchEvent event) {
        String matchId = event.getMatchId();
        MatchState state = repository.findById(matchId).orElse(
                MatchState.builder()
                        .matchId(matchId)
                        .homeTeam("Real Madrid") // Ideally should come from event or setup
                        .awayTeam("Barcelona")
                        .status("SCHEDULED")
                        .build()
        );

        state.getEvents().add(event);

        switch (event.getType()) {
            case "START":
                state.setStatus("LIVE");
                break;
            case "END":
                state.setStatus("FINISHED");
                break;
            case "GOAL":
                if (state.getHomeTeam().equals(event.getTeam())) {
                    state.setHomeScore(state.getHomeScore() + 1);
                } else {
                    state.setAwayScore(state.getAwayScore() + 1);
                }
                break;
        }

        repository.save(state);
        log.info("Updated match state: {}", state);
    }
    
    public Optional<MatchState> getMatchState(String matchId) {
        return repository.findById(matchId);
    }
}
