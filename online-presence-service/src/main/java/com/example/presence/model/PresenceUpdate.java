package com.example.presence.model;

public class PresenceUpdate {
    private String userId;
    private UserStatus status;
    private long lastActiveTimestamp;

    public PresenceUpdate() {
    }

    public PresenceUpdate(String userId, UserStatus status, long lastActiveTimestamp) {
        this.userId = userId;
        this.status = status;
        this.lastActiveTimestamp = lastActiveTimestamp;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public long getLastActiveTimestamp() {
        return lastActiveTimestamp;
    }

    public void setLastActiveTimestamp(long lastActiveTimestamp) {
        this.lastActiveTimestamp = lastActiveTimestamp;
    }
}
