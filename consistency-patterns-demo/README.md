# Strong Consistency vs Eventual Consistency Demo

A Spring Boot application demonstrating the differences between strong and eventual consistency patterns.

## Overview

| Pattern | Endpoint | Behavior | Response Time | Data State |
|---------|----------|----------|---------------|------------|
| **Strong** | `POST /api/strong/orders` | Blocks until complete | Higher | Always consistent |
| **Eventual** | `POST /api/eventual/orders` | Returns immediately | Very low | Eventually consistent |

## Quick Start

### 1. Start Kafka (for eventual consistency)
```bash
cd d:\Trae\spring-boot-projects\consistency-patterns-demo
docker-compose up -d
```

### 2. Run the Application
```bash
mvn spring-boot:run
```

### 3. Test Strong Consistency
```bash
# This request BLOCKS until order is confirmed
curl -X POST http://localhost:8080/api/strong/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 5}'
```
Response: Order immediately CONFIRMED (blocking)

### 4. Test Eventual Consistency
```bash
# This request returns IMMEDIATELY
curl -X POST http://localhost:8080/api/eventual/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 5}'
```
Response: Order PENDING (non-blocking)

```bash
# Check status later
curl http://localhost:8080/api/eventual/orders/1
```
Response: Order CONFIRMED or FAILED (after async processing)

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/strong/orders` | Create order (blocking) |
| POST | `/api/eventual/orders` | Create order (async) |
| GET | `/api/eventual/orders/{id}` | Check order status |
| GET | `/api/compare` | Compare both patterns |
| GET | `/api/products` | List products with inventory |
| GET | `/api/orders` | List all orders |
| GET | `/swagger-ui.html` | API documentation |

## When to Use Each

### Strong Consistency
- Financial transactions
- Banking operations
- Booking systems (limited seats)
- Critical inventory management

### Eventual Consistency
- Social media (likes, shares)
- Analytics and logging
- Email notifications
- Non-critical updates

## Architecture

```
Strong Consistency:
Request -> Transaction Lock -> Check Stock -> Update Inventory -> Create Order -> Commit -> Response (BLOCKED)

Eventual Consistency:
Request -> Create PENDING Order -> Publish Event -> Response (IMMEDIATE)
                                        |
                                        v
                                    [Kafka]
                                        |
                                        v
                              Inventory Consumer -> Update Stock -> Update Order Status
```

## Configuration

Processing delay (for demo visualization):
```yaml
app:
  processing-delay: 2000  # 2 seconds delay
```
