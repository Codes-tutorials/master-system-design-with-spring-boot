package com.example.presence.controller;

import com.example.presence.model.HeartbeatRequest;
import com.example.presence.model.UserStatus;
import com.example.presence.service.PresenceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/presence")
public class PresenceController {

    private final PresenceService presenceService;

    public PresenceController(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<String> sendHeartbeat(@RequestBody HeartbeatRequest request) {
        presenceService.updateHeartbeat(request);
        return ResponseEntity.ok("Heartbeat received");
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserStatus> getUserStatus(@PathVariable String userId) {
        return ResponseEntity.ok(presenceService.getStatus(userId));
    }
}
