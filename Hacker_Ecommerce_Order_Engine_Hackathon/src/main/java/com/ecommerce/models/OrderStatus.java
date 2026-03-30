package com.ecommerce.models;

public enum OrderStatus {
    CREATED,
    PENDING_PAYMENT,
    PAID,
    SHIPPED,
    DELIVERED,
    FAILED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus nextState) {
        switch (this) {
            case CREATED:
                return nextState == PENDING_PAYMENT || nextState == CANCELLED || nextState == FAILED;
            case PENDING_PAYMENT:
                return nextState == PAID || nextState == FAILED || nextState == CANCELLED;
            case PAID:
                return nextState == SHIPPED || nextState == CANCELLED;
            case SHIPPED:
                return nextState == DELIVERED || nextState == CANCELLED; // Return transit
            case DELIVERED:
                return nextState == CANCELLED; // Represents a return for simplicity
            case FAILED:
            case CANCELLED:
                return false; // Terminal states
            default:
                return false;
        }
    }
}
