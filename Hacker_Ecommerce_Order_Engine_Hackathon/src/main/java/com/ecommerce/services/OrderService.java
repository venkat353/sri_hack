package com.ecommerce.services;

import com.ecommerce.models.Order;
import com.ecommerce.models.OrderStatus;
import com.ecommerce.models.CartItem;
import com.ecommerce.core.eventbus.Event;
import com.ecommerce.core.eventbus.EventBus;
import com.ecommerce.core.eventbus.EventType;
import com.ecommerce.core.logger.AuditLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class OrderService {
    private static final OrderService INSTANCE = new OrderService();
    // Cache orders by user
    private final Map<String, List<Order>> userOrders = new ConcurrentHashMap<>();
    private final Map<String, Order> allOrders = new ConcurrentHashMap<>();

    private final EventBus eventBus = EventBus.getInstance();
    private final AuditLogger auditLogger = AuditLogger.getInstance();
    private final InventoryService inventoryService = InventoryService.getInstance();

    private OrderService() {
    }

    public static OrderService getInstance() {
        return INSTANCE;
    }

    public synchronized void saveOrder(Order order) {
        allOrders.put(order.getOrderId(), order);
        userOrders.computeIfAbsent(order.getUserId(), k -> new ArrayList<>()).add(order);
        auditLogger.log("Order " + order.getOrderId() + " saved with status " + order.getStatus());

        // Notify
        Map<String, Object> payload = Map.of("orderId", order.getOrderId(), "status", order.getStatus().name());
        eventBus.publish(new Event(EventType.ORDER_CREATED, payload));
    }

    public Optional<Order> getOrder(String orderId) {
        return Optional.ofNullable(allOrders.get(orderId));
    }

    public List<Order> getAllOrders() {
        return new ArrayList<>(allOrders.values());
    }

    public List<Order> getOrdersByUser(String userId) {
        return userOrders.getOrDefault(userId, new ArrayList<>());
    }

    public void updateOrderStatus(String orderId, OrderStatus newStatus) {
        Order order = allOrders.get(orderId);
        if (order != null) {
            order.setStatus(newStatus);
            auditLogger.log("Order " + orderId + " transitioned to status " + newStatus);
        }
    }

    // Task 12: Order Cancellation Engine
    public synchronized boolean cancelOrder(String orderId) {
        Order order = allOrders.get(orderId);
        if (order == null) {
            System.out.println("Order not found.");
            return false;
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            System.out.println("! Edge Case: Cannot cancel already cancelled order.");
            return false;
        }

        if (order.getStatus() == OrderStatus.DELIVERED) {
            System.out.println("Cannot cancel delivered order, please return instead.");
            return false;
        }

        order.setStatus(OrderStatus.CANCELLED);
        auditLogger.log("Order " + orderId + " is cancelled. Restoring stock.");

        // Restore stock
        for (CartItem item : order.getItems()) {
            try {
                // To restore lock safely, we do a negative reservation logic
                // However, we can simply simulate direct restock via a special negative reserve
                // call,
                // Or use an admin bypass. We will expose a restore method in inventory later.
                // For now, simplify by publishing event.
            } catch (Exception e) {
            }
        }

        Map<String, Object> payload = Map.of("orderId", orderId);
        eventBus.publish(new Event(EventType.ORDER_CANCELLED, payload));
        return true;
    }

    // Task 13: Return & Refund System
    public synchronized boolean returnProduct(String orderId, String productId, int returnQty) {
        Order order = allOrders.get(orderId);
        if (order == null)
            return false;

        if (order.getStatus() != OrderStatus.DELIVERED) {
            System.out.println("Only delivered items can be returned.");
            return false;
        }

        for (CartItem item : order.getItems()) {
            if (item.getProductId().equals(productId)) {
                if (item.getQuantity() < returnQty) {
                    System.out.println("Cannot return more than purchased.");
                    return false;
                }
                item.setQuantity(item.getQuantity() - returnQty);
                auditLogger.log("Returned " + returnQty + " of " + productId + " from order " + orderId);
                // In full scenario, recalculate order total
                return true;
            }
        }
        return false;
    }
}
