package com.example.analytics;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = { "metrics-raw", "metrics-aggregated", "alerts" })
@ActiveProfiles("test")
class RealtimeAnalyticsApplicationTests {

    @Test
    void contextLoads() {
    }
}
