package com.example.flashsale.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import redis.embedded.RedisServer;

@Configuration
public class EmbeddedRedisConfig {

    private static final Logger log = LoggerFactory.getLogger(EmbeddedRedisConfig.class);

    @Value("${app.embedded-redis.enabled:false}")
    private boolean enabled;

    @Value("${spring.data.redis.port:6379}")
    private int port;

    private RedisServer redisServer;

    @PostConstruct
    public void startRedis() {
        if (enabled) {
            try {
                redisServer = new RedisServer(port);
                redisServer.start();
                log.info("Embedded Redis started on port {}", port);
            } catch (Exception e) {
                log.error("Failed to start embedded Redis", e);
            }
        }
    }

    @PreDestroy
    public void stopRedis() {
        if (redisServer != null) {
            try {
                redisServer.stop();
                log.info("Embedded Redis stopped");
            } catch (Exception e) {
                log.error("Failed to stop embedded Redis", e);
            }
        }
    }
}
