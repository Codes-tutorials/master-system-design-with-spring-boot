package com.example.activity.controller;

import com.example.activity.analytics.ActivityAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/activity/analytics")
public class ActivityAnalyticsController {

    private final ActivityAnalyticsService analyticsService;

    public ActivityAnalyticsController(ActivityAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, Long>> getAllUserCounts() {
        return ResponseEntity.ok(analyticsService.getAllUserEventCounts());
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<Long> getUserCount(@PathVariable String userId) {
        return ResponseEntity.ok(analyticsService.getUserEventCount(userId));
    }

    @GetMapping("/pages")
    public ResponseEntity<Map<String, Long>> getAllPageCounts() {
        return ResponseEntity.ok(analyticsService.getAllPageViewCounts());
    }

    @GetMapping("/pages/{page}")
    public ResponseEntity<Long> getPageCount(@PathVariable String page) {
        return ResponseEntity.ok(analyticsService.getPageViewCount(page));
    }
}

