package com.example.analytics.controller;

import com.example.analytics.model.Alert;
import com.example.analytics.model.AlertRule;
import com.example.analytics.service.AlertEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing alerts and alert rules.
 */
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
@Tag(name = "Alerts", description = "Alerts management API")
public class AlertController {

    private final AlertEvaluatorService alertEvaluatorService;

    @GetMapping
    @Operation(summary = "Get recent alerts", description = "Returns the most recent alerts triggered by the system")
    public ResponseEntity<List<Alert>> getRecentAlerts() {
        return ResponseEntity.ok(alertEvaluatorService.getRecentAlerts());
    }

    @GetMapping("/rules")
    @Operation(summary = "Get configured alert rules", description = "Returns all configured alert rules")
    public ResponseEntity<List<AlertRule>> getAlertRules() {
        return ResponseEntity.ok(alertEvaluatorService.getAlertRules());
    }
}
