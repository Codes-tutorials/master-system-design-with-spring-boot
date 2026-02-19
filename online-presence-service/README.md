# Online Presence Indicator Service

A real-time service to track and broadcast user availability (Online, Offline, Away), built with Spring Boot and WebSockets.

## 🚀 Quick Start

1.  **Run the app**: `mvn spring-boot:run`
2.  **Base URL**: `http://localhost:8080`

## 📂 Project Structure

*   `config`: WebSocket configuration (`/ws-presence`, STOMP).
*   `controller`: REST endpoints for heartbeats.
*   `service`: Business logic for timeouts and status updates.
*   `repository`: In-memory storage (can be swapped for Redis).
*   `model`: Data classes (`UserStatus`, `HeartbeatRequest`).

## 🔌 API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/presence/heartbeat` | Send keep-alive signal. Body: `{ "userId": "123" }` |
| `GET` | `/api/v1/presence/{userId}` | Check user status. |
| `WS` | `/ws-presence` | WebSocket endpoint. |
| `SUB` | `/topic/presence/{userId}` | Subscribe to user updates. |

## 🧠 Key Logic

*   **Heartbeat**: Clients must send a heartbeat every 30s.
*   **Timeout**: A background job (`@Scheduled`) runs every 10s. If a user hasn't sent a heartbeat in >30s, they are marked `OFFLINE`.
*   **Real-time**: Status changes are pushed immediately via WebSockets.

## 📚 Documentation
Detailed design docs are available in the `docs/` folder:
*   [High-Level Design (HLD)](docs/HLD.md)
*   [Low-Level Design (LLD)](docs/LLD.md)
