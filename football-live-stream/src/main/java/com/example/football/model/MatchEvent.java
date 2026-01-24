package com.example.football.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchEvent implements Serializable {
    private String matchId;
    private String type; // GOAL, CARD, START, END, UPDATE
    private String description;
    private String team;
    private String player;
    private String minute;
    private long timestamp;
}
