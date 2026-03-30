package com.ecommerce.models;

import java.util.ArrayList;
import java.util.List;

public class Order {
    private String orderId;
    private String userId;
    private List<CartItem> items;
    private double totalAmount;
    private double discountApplied;
    private String appliedCoupon;
    private OrderStatus status;

    public Order(String orderId, String userId, List<CartItem> items, double totalAmount, double discountApplied, String appliedCoupon) {
        this.orderId = orderId;
        this.userId = userId;
        this.items = new ArrayList<>(items);
        this.totalAmount = totalAmount;
        this.discountApplied = discountApplied;
        this.appliedCoupon = appliedCoupon;
        this.status = OrderStatus.CREATED;
    }

    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public List<CartItem> getItems() { return new ArrayList<>(items); }
    public double getTotalAmount() { return totalAmount; }
    public double getDiscountApplied() { return discountApplied; }
    public String getAppliedCoupon() { return appliedCoupon; }
    
    public synchronized OrderStatus getStatus() { return status; }
    
    public synchronized void setStatus(OrderStatus newStatus) {
        if (!status.canTransitionTo(newStatus)) {
            throw new IllegalStateException("Invalid state transition from " + status + " to " + newStatus);
        }
        this.status = newStatus;
    }

    public synchronized void setStatusForce(OrderStatus newStatus) {
        // Used only by internal system orchestrators during rollbacks where rules don't strictly apply
        this.status = newStatus;
    }

    @Override
    public String toString() {
        return "Order{" + "id='" + orderId + '\'' + ", user='" + userId + '\'' +
                ", amount=" + totalAmount + ", discount=" + discountApplied + 
                ", status=" + status + '}';
    }
}
