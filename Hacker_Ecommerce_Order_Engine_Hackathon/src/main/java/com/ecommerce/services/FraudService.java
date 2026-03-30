package com.ecommerce.services;

import com.ecommerce.core.eventbus.Event;
import com.ecommerce.core.eventbus.EventBus;
import com.ecommerce.core.eventbus.EventType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FraudService {
    private static final FraudService INSTANCE = new FraudService();
    private final EventBus eventBus = EventBus.getInstance();

    // userId -> list of order timestamps
    private final Map<String, List<Long>> userOrderTimestamps = new ConcurrentHashMap<>();

    private FraudService() {
    }

    public static FraudService getInstance() {
        return INSTANCE;
    }

    public void checkFraud(String userId, double orderAmount) {
        // High-value orders
        if (orderAmount > 5000) {
            triggerAlert(userId, "Suspicious high-value order: $" + orderAmount);
            return;
        }

        // 3 orders in 1 minute
        long now = System.currentTimeMillis();
        List<Long> times = userOrderTimestamps.computeIfAbsent(userId, k -> new ArrayList<>());

        synchronized (times) {
            times.removeIf(t -> now - t > 60000); // remove orders older than 1 minute
            times.add(now);

            if (times.size() >= 3) {
                triggerAlert(userId, "High order frequency: " + times.size() + " orders in the last minute");
            }
        }
    }

    private void triggerAlert(String userId, String reason) {
        System.out.println("FRAUD ALERT: User " + userId + " flagged. Reason: " + reason);
        Map<String, Object> payload = Map.of("userId", userId, "reason", reason);
        eventBus.publish(new Event(EventType.FRAUD_ALERT_TRIGGERED, payload));
    }
}
