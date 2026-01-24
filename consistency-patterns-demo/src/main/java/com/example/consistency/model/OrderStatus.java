package com.example.consistency.model;

/**
 * Order status representing the lifecycle of an order.
 */
public enum OrderStatus {
    /**
     * Order created but not yet processed (eventual consistency)
     */
    PENDING,

    /**
     * Order confirmed and inventory reserved
     */
    CONFIRMED,

    /**
     * Order failed due to insufficient stock or other issues
     */
    FAILED,

    /**
     * Order cancelled by user or system
     */
    CANCELLED
}
