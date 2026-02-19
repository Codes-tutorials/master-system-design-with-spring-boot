package com.example.presence;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OnlinePresenceApplication {
    public static void main(String[] args) {
        SpringApplication.run(OnlinePresenceApplication.class, args);
    }
}
