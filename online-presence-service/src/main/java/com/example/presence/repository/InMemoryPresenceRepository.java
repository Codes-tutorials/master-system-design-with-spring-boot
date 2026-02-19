package com.example.presence.repository;

import com.example.presence.model.UserStatus;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class InMemoryPresenceRepository implements PresenceRepository {

    // userId -> timestamp
    private final Map<String, Long> lastActiveMap = new ConcurrentHashMap<>();
    
    // userId -> specific status (optional override)
    private final Map<String, UserStatus> statusMap = new ConcurrentHashMap<>();

    @Override
    public void saveUserActive(String userId, long timestamp) {
        lastActiveMap.put(userId, timestamp);
        statusMap.put(userId, UserStatus.ONLINE);
    }

    @Override
    public Long getLastActive(String userId) {
        return lastActiveMap.get(userId);
    }

    @Override
    public void setUserStatus(String userId, UserStatus status) {
        statusMap.put(userId, status);
    }

    @Override
    public UserStatus getUserStatus(String userId) {
        return statusMap.getOrDefault(userId, UserStatus.OFFLINE);
    }

    @Override
    public Set<String> getOnlineUsers() {
        return statusMap.entrySet().stream()
                .filter(e -> e.getValue() == UserStatus.ONLINE)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
}
