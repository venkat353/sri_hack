package com.ecommerce.core.eventbus;

public enum EventType {
    ORDER_CREATED,
    PAYMENT_SUCCESS,
    PAYMENT_FAILED,
    INVENTORY_UPDATED,
    ORDER_CANCELLED,
    FRAUD_ALERT_TRIGGERED
}
