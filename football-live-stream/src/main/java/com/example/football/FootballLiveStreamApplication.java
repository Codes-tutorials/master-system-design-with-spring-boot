package com.example.football;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FootballLiveStreamApplication {

    public static void main(String[] args) {
        SpringApplication.run(FootballLiveStreamApplication.class, args);
    }

}
