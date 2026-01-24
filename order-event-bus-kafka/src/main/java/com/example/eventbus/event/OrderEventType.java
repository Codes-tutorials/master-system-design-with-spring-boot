package com.example.eventbus.event;

public enum OrderEventType {
    ORDER_CREATED,
    PAYMENT_SUCCEEDED,
    INVENTORY_RESERVED,
    INVENTORY_FAILED,
    ORDER_CANCELLED,
    SHIPMENT_REQUESTED
}

