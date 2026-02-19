# Low-Level Design (LLD): Online Presence Indicator Service

## 1. Class Design

### 1.1 Core Components
*   **`PresenceController`**:
    *   REST Endpoints for heartbeats and manual status updates.
    *   `POST /api/v1/presence/heartbeat`
    *   `GET /api/v1/presence/{userId}`
*   **`PresenceService`**:
    *   Business logic.
    *   `updateHeartbeat(String userId)`
    *   `getUserStatus(String userId)`
    *   `getBulkUserStatus(List<String> userIds)`
*   **`PresenceRepository` (Interface)**:
    *   `saveUserActive(String userId, long timestamp)`
    *   `getLastActive(String userId)`
    *   *Implementation*: `RedisPresenceRepository` (Production) or `InMemoryPresenceRepository` (Dev/Test).
*   **`WebSocketController`**:
    *   Handles STOMP messages if clients prefer WebSocket for heartbeats.
    *   `/app/heartbeat`

### 1.2 Data Models
*   **`UserStatus` (Enum)**:
    *   `ONLINE`: Active within last X seconds.
    *   `AWAY`: Explicitly set or inactive for Y minutes (optional feature).
    *   `OFFLINE`: No heartbeat for > X seconds.
*   **`HeartbeatRequest`**:
    *   `userId` (String)
    *   `status` (UserStatus - optional)
*   **`PresenceUpdateEvent`**:
    *   Payload sent to clients via WebSocket.
    *   `userId`
    *   `status`
    *   `lastActive`

## 2. API Specification

### 2.1 REST API
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/presence/heartbeat` | Updates the calling user's last active timestamp. |
| `GET` | `/api/v1/presence/{userId}` | Returns `ONLINE` or `OFFLINE` based on data. |
| `POST` | `/api/v1/presence/batch` | Takes a list of userIds, returns map of statuses. |

### 2.2 WebSocket Topics (STOMP)
*   **Subscribe**: `/topic/presence/{userId}`
    *   Clients subscribe to this to hear about specific user changes.
    *   *Note*: In a real social app, you'd likely subscribe to a personal queue `/user/queue/presence` and the server determines which friends' updates to send you. For this demo, we'll use public topics for simplicity.

## 3. Implementation Details

### 3.1 Heartbeat Logic
```java
public void updateHeartbeat(String userId) {
    long now = System.currentTimeMillis();
    repository.save(userId, now, TTL_SECONDS); // TTL = 30s
    // Optional: If status changed from Offline -> Online, publish event
}
```

### 3.2 Status Check Logic
```java
public UserStatus getStatus(String userId) {
    Long lastActive = repository.getLastActive(userId);
    if (lastActive == null) return UserStatus.OFFLINE;
    
    long diff = System.currentTimeMillis() - lastActive;
    if (diff < THRESHOLD_ONLINE) return UserStatus.ONLINE;
    return UserStatus.OFFLINE;
}
```

## 4. Configuration
*   **`RedisConfig`**: Setup `RedisTemplate`.
*   **`WebSocketConfig`**: Enable STOMP over WebSocket, configure message broker.
