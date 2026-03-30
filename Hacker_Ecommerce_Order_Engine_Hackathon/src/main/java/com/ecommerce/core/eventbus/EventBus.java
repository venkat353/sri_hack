package com.ecommerce.core.eventbus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class EventBus {
    private static final EventBus INSTANCE = new EventBus();
    private final Map<EventType, List<Consumer<Event>>> listeners = new ConcurrentHashMap<>();

    private EventBus() {
    }

    public static EventBus getInstance() {
        return INSTANCE;
    }

    public synchronized void subscribe(EventType type, Consumer<Event> listener) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(listener);
    }

    public void publish(Event event) {
        List<Consumer<Event>> typeListeners = listeners.getOrDefault(event.getType(), new ArrayList<>());
        // Creates a simple event queue processing synchronously to simulate strict
        // ordering
        // In a real microservice, this would be pushed to Kafka/RabbitMQ
        for (Consumer<Event> listener : typeListeners) {
            try {
                listener.accept(event);
            } catch (Exception e) {
                System.err.println("Event listener failed for event " + event.getType() + ": " + e.getMessage());
                // Failure stops next events behavior
                break;
            }
        }
    }
}
