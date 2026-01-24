package com.example.football.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash("MatchState")
public class MatchState implements Serializable {
    @Id
    private String matchId;
    private int homeScore;
    private int awayScore;
    private String status;
    private String homeTeam;
    private String awayTeam;
    
    @Builder.Default
    private List<MatchEvent> events = new ArrayList<>();
}
