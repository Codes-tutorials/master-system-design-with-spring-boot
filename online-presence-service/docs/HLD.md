# High-Level Design (HLD): Online Presence Indicator Service

## 1. Introduction
The Online Presence Indicator Service is a real-time system designed to track and broadcast the availability status (e.g., Online, Offline, Away) of users. It is a critical component for chat applications, collaboration tools, and social platforms.

## 2. System Architecture

### 2.1 Components
1.  **Client Applications**:
    -   Web/Mobile apps.
    -   Send **Heartbeats** (Keep-Alive signals) periodically (e.g., every 30 seconds).
    -   Listen for status updates via **WebSocket**.
2.  **Load Balancer**:
    -   Distributes incoming HTTP/WebSocket traffic across service instances.
3.  **Presence Service (Application Server)**:
    -   **Heartbeat API**: Updates user timestamp in the store.
    -   **WebSocket Server**: Manages active connections and pushes real-time status updates to friends/subscribers.
    -   **Status Logic**: Determines status based on last heartbeat time.
4.  **Distributed Cache / Storage (Redis)**:
    -   Stores user presence state (UserId -> Timestamp).
    -   Uses TTL (Time-To-Live) keys to auto-expire "Online" status if the server crashes or user disconnects abruptly.
    -   Pub/Sub channel for syncing status updates across multiple server instances (if scaled).

### 2.2 Data Flow
1.  **User Comes Online**:
    -   Client connects to WebSocket.
    -   Client sends `POST /heartbeat`.
    -   Server updates Redis: `SET presence:{userId} {timestamp} EX 40`.
2.  **Maintaining Presence**:
    -   Client sends heartbeat every 30s.
    -   Server resets Redis TTL.
3.  **User Goes Offline**:
    -   **Graceful**: Client calls `POST /logout` or closes WebSocket -> Server deletes Redis key.
    -   **Ungraceful** (Crash/Network Loss): Redis key expires after 40s (TTL).
4.  **Broadcasting Updates**:
    -   When User A status changes, Server looks up User A's subscribers (friends).
    -   Server pushes "User A is Online" event to subscribers via WebSocket.

## 3. Scalability
-   **Stateless HTTP Layer**: Any instance can handle heartbeats.
-   **Stateful WebSocket Layer**:
    -   Users maintain persistent connection to one specific instance.
    -   Redis Pub/Sub is used to broadcast "User A Changed" events to *all* instances, so the instance holding User B's connection can notify User B.

## 4. Key Technologies
-   **Java / Spring Boot**: Core application framework.
-   **Spring WebSocket (STOMP)**: Real-time communication.
-   **Redis**: High-speed storage for ephemeral presence data and Pub/Sub.
