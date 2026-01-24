package com.example.consistency;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Strong Consistency vs Eventual Consistency Demo Application.
 * 
 * This application demonstrates the differences between:
 * 
 * 1. STRONG CONSISTENCY (POST /api/strong/orders)
 * - Synchronous, blocking operations
 * - Uses pessimistic locking (@Lock(PESSIMISTIC_WRITE))
 * - Transaction isolation: SERIALIZABLE
 * - Response waits until all operations complete
 * - Order is CONFIRMED or fails immediately
 * 
 * 2. EVENTUAL CONSISTENCY (POST /api/eventual/orders)
 * - Asynchronous, non-blocking operations
 * - Uses Kafka events for async processing
 * - Response returns immediately with PENDING status
 * - Inventory updated later via event consumer
 * - Check order status later (GET /api/eventual/orders/{id})
 */
@SpringBootApplication
public class ConsistencyPatternsApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsistencyPatternsApplication.class, args);
    }
}
