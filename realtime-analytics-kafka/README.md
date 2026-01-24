# Real-Time Analytics and Monitoring with Kafka

A production-ready Spring Boot application for real-time metrics collection, stream processing, and threshold-based alerting.

## Features

- **Metrics Ingestion**: REST API to receive metrics from applications
- **Kafka Streams Processing**: Real-time aggregation with 1-minute tumbling windows
- **Alerting System**: Threshold-based alerts with Slack and PagerDuty integration
- **Production Ready**: Actuator health checks, Prometheus metrics, Swagger docs

## Architecture

```
Applications → REST API → Kafka (metrics-raw) → Kafka Streams → Kafka (metrics-aggregated)
                                                                        ↓
                                                              Alert Evaluator → Slack/PagerDuty
```

## Quick Start

### 1. Start Kafka Infrastructure

```bash
docker-compose up -d
```

### 2. Run the Application

```bash
./mvnw spring-boot:run
```

### 3. Send a Test Metric

```bash
curl -X POST http://localhost:8080/api/v1/metrics \
  -H "Content-Type: application/json" \
  -d '{
    "name": "api.orders.latency",
    "type": "LATENCY",
    "value": 150.5,
    "unit": "ms",
    "source": "order-service"
  }'
```

### 4. Send Batch Metrics

```bash
curl -X POST http://localhost:8080/api/v1/metrics/batch \
  -H "Content-Type: application/json" \
  -d '[
    {"name": "cpu_usage", "type": "CPU_USAGE", "value": 75.5, "unit": "percent", "source": "server-1"},
    {"name": "cpu_usage", "type": "CPU_USAGE", "value": 82.3, "unit": "percent", "source": "server-2"},
    {"name": "error_rate", "type": "ERROR_RATE", "value": 2.5, "unit": "percent", "source": "api-gateway"}
  ]'
```

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/metrics` | Ingest single metric |
| POST | `/api/v1/metrics/batch` | Ingest batch of metrics |
| GET | `/api/v1/alerts` | Get recent alerts |
| GET | `/api/v1/alerts/rules` | Get configured alert rules |

## Swagger UI

Access the API documentation at: `http://localhost:8080/swagger-ui.html`

## Configuration

### Alert Rules

Configure alert rules in `application.yml`:

```yaml
alerting:
  enabled: true
  rules:
    - name: high-error-rate
      metric-name: error_rate
      metric-type: ERROR_RATE
      operator: GREATER_THAN
      threshold: 5.0
      severity: CRITICAL
      enabled: true
```

### Slack Integration

```yaml
alerting:
  slack:
    enabled: true
    webhook-url: ${SLACK_WEBHOOK_URL}
    channel: "#alerts"
```

### PagerDuty Integration

```yaml
alerting:
  pagerduty:
    enabled: true
    routing-key: ${PAGERDUTY_ROUTING_KEY}
```

## Monitoring

- **Health Check**: `http://localhost:8080/actuator/health`
- **Prometheus Metrics**: `http://localhost:8080/actuator/prometheus`
- **Kafka UI**: `http://localhost:8090`

## Metric Types

| Type | Description |
|------|-------------|
| LATENCY | Response time metrics (ms) |
| ERROR_RATE | Error percentage |
| CPU_USAGE | CPU utilization (%) |
| MEMORY_USAGE | Memory utilization (%) |
| BUSINESS_KPI | Custom business metrics |

## Technology Stack

- Spring Boot 3.2.x
- Apache Kafka & Kafka Streams
- Spring WebFlux (for async notifications)
- Micrometer + Prometheus
- SpringDoc OpenAPI (Swagger)
- Docker Compose
