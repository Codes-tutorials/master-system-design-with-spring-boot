package com.example.presence.repository;

import com.example.presence.model.UserStatus;
import java.util.Map;
import java.util.Set;

public interface PresenceRepository {
    void saveUserActive(String userId, long timestamp);
    Long getLastActive(String userId);
    void setUserStatus(String userId, UserStatus status);
    UserStatus getUserStatus(String userId);
    Set<String> getOnlineUsers();
}
