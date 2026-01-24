package com.example.analytics.notification;

import com.example.analytics.model.Alert;

/**
 * Interface for notification services that send alerts to external channels.
 */
public interface NotificationService {

    /**
     * Send an alert notification.
     * 
     * @param alert The alert to send
     */
    void sendAlert(Alert alert);

    /**
     * Check if this notification service is enabled.
     * 
     * @return true if enabled
     */
    boolean isEnabled();
}
