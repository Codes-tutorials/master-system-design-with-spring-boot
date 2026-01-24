package com.example.analytics.model;

/**
 * Alert severity levels for categorizing alerts.
 */
public enum Severity {
    /**
     * Informational alerts - no immediate action required
     */
    INFO,

    /**
     * Warning alerts - should be investigated
     */
    WARNING,

    /**
     * Critical alerts - immediate action required
     */
    CRITICAL
}
