package com.ecommerce.core.eventbus;

import java.util.HashMap;
import java.util.Map;

public class Event {
    private final EventType type;
    private final Map<String, Object> payload;
    private final long timestamp;

    public Event(EventType type, Map<String, Object> payload) {
        this.type = type;
        this.payload = payload != null ? new HashMap<>(payload) : new HashMap<>();
        this.timestamp = System.currentTimeMillis();
    }

    public EventType getType() { return type; }
    public Map<String, Object> getPayload() { return payload; }
    public long getTimestamp() { return timestamp; }
}
