package com.example.eventbus.controller;

import com.example.eventbus.analytics.OrderAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/orders/analytics")
public class OrderAnalyticsController {

    private final OrderAnalyticsService analyticsService;

    public OrderAnalyticsController(OrderAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, Long>> getAllUserCounts() {
        return ResponseEntity.ok(analyticsService.getAllUserOrderCounts());
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<Long> getUserCount(@PathVariable String userId) {
        return ResponseEntity.ok(analyticsService.getUserOrderCount(userId));
    }

    @GetMapping("/event-types")
    public ResponseEntity<Map<String, Long>> getEventTypeCounts() {
        return ResponseEntity.ok(analyticsService.getEventTypeCounts());
    }
}

