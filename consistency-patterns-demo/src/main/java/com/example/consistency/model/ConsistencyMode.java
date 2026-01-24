package com.example.consistency.model;

/**
 * Consistency mode for demonstrating different patterns.
 */
public enum ConsistencyMode {
    /**
     * Strong consistency - synchronous, blocking operations
     */
    STRONG,

    /**
     * Eventual consistency - asynchronous, non-blocking operations
     */
    EVENTUAL
}
