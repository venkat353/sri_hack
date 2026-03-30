package com.ecommerce.services;

import com.ecommerce.core.eventbus.Event;
import com.ecommerce.core.eventbus.EventBus;
import com.ecommerce.core.eventbus.EventType;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class PaymentService {
    private static final PaymentService INSTANCE = new PaymentService();
    private final EventBus eventBus = EventBus.getInstance();
    private final Random random = new Random();
    private boolean forceFailure = false;

    private PaymentService() {
    }

    public static PaymentService getInstance() {
        return INSTANCE;
    }

    public void setForceFailure(boolean force) {
        this.forceFailure = force;
    }

    public boolean processPayment(String orderId, double amount) {
        System.out.println("Processing payment for order " + orderId + " of amount $" + amount);

        // Simulate Task 6: Payment Simulation (Success / Random Failure)
        // Also simulate Task 18: Failure Injection System
        boolean isSuccess = true;
        if (forceFailure || random.nextInt(100) < 20) { // 20% random failure rate
            isSuccess = false;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", orderId);
        payload.put("amount", amount);

        if (isSuccess) {
            eventBus.publish(new Event(EventType.PAYMENT_SUCCESS, payload));
            System.out.println("Payment SUCCESS for order " + orderId);
            return true;
        } else {
            eventBus.publish(new Event(EventType.PAYMENT_FAILED, payload));
            System.out.println("Payment FAILED for order " + orderId);
            return false;
        }
    }
}
