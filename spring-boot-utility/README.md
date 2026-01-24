# Spring Boot Utility - Large Data API Examples

Examples demonstrating how to send 200+ items from a Spring Boot API endpoint.

## Quick Start

```bash
cd d:\Trae\spring-boot-projects\spring-boot-utility
mvn spring-boot:run
```

Open: http://localhost:8080/swagger-ui.html

## Approaches

### 1. Simple List Response
```bash
# Returns all 200 items at once
curl http://localhost:8080/api/v1/simple/products?count=200
```
**Best for:** Small datasets (< 1000 items)

### 2. Pagination
```bash
# Get page 0 with 20 items per page
curl "http://localhost:8080/api/v1/paginated/products?page=0&size=20&total=200"

# Get pagination info
curl "http://localhost:8080/api/v1/paginated/products/info?size=20&total=200"
```
**Best for:** UI lists, tables

### 3. Streaming Response
```bash
# Stream as JSON array
curl http://localhost:8080/api/v1/streaming/products?count=500

# Stream as NDJSON (newline-delimited)
curl http://localhost:8080/api/v1/streaming/products/ndjson?count=500

# Download as CSV
curl http://localhost:8080/api/v1/streaming/products/csv?count=500 -o products.csv
```
**Best for:** Large exports, file downloads

### 4. Reactive Flux
```bash
# Stream with backpressure
curl http://localhost:8080/api/v1/reactive/products?count=500

# Server-Sent Events (real-time)
curl http://localhost:8080/api/v1/reactive/products/sse?count=100&delayMs=100

# Infinite stream (Ctrl+C to stop)
curl http://localhost:8080/api/v1/reactive/products/infinite?intervalMs=1000
```
**Best for:** Real-time updates, dashboards

## Comparison

| Approach | Memory | Response Time | Use Case |
|----------|--------|---------------|----------|
| Simple List | High | Blocked | < 1000 items |
| Pagination | Low | Fast per page | UI lists |
| Streaming | Very Low | Progressive | Exports, large data |
| Reactive | Very Low | Progressive | Real-time, SSE |

## API Overview

```bash
curl http://localhost:8080/api
```

Returns a comparison of all approaches with recommendations.
