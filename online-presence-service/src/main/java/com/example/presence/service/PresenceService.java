package com.example.presence.service;

import com.example.presence.model.HeartbeatRequest;
import com.example.presence.model.PresenceUpdate;
import com.example.presence.model.UserStatus;
import com.example.presence.repository.PresenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class PresenceService {

    private static final Logger log = LoggerFactory.getLogger(PresenceService.class);

    private final PresenceRepository repository;
    private final SimpMessagingTemplate messagingTemplate;

    private static final long OFFLINE_THRESHOLD_MS = 30000; // 30 seconds

    public PresenceService(PresenceRepository repository, SimpMessagingTemplate messagingTemplate) {
        this.repository = repository;
        this.messagingTemplate = messagingTemplate;
    }

    public void updateHeartbeat(HeartbeatRequest request) {
        String userId = request.getUserId();
        long now = System.currentTimeMillis();
        
        repository.saveUserActive(userId, now);
        
        // Notify subscribers that user is ONLINE
        messagingTemplate.convertAndSend("/topic/presence/" + userId, 
                new PresenceUpdate(userId, UserStatus.ONLINE, now));
    }

    public UserStatus getStatus(String userId) {
        Long lastActive = repository.getLastActive(userId);
        if (lastActive == null) return UserStatus.OFFLINE;

        long diff = System.currentTimeMillis() - lastActive;
        if (diff > OFFLINE_THRESHOLD_MS) {
            return UserStatus.OFFLINE;
        }
        return repository.getUserStatus(userId);
    }

    // Scheduled task to check for inactive users and mark them offline
    @Scheduled(fixedRate = 10000) // Check every 10 seconds
    public void checkInactiveUsers() {
        Set<String> onlineUsers = repository.getOnlineUsers();
        long now = System.currentTimeMillis();

        for (String userId : onlineUsers) {
            Long lastActive = repository.getLastActive(userId);
            if (lastActive != null && (now - lastActive > OFFLINE_THRESHOLD_MS)) {
                log.info("User {} timed out. Marking OFFLINE.", userId);
                repository.setUserStatus(userId, UserStatus.OFFLINE);
                
                // Notify subscribers
                messagingTemplate.convertAndSend("/topic/presence/" + userId, 
                        new PresenceUpdate(userId, UserStatus.OFFLINE, lastActive));
            }
        }
    }
}
