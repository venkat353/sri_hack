package com.ecommerce.services;

import com.ecommerce.exceptions.StockAllocationException;
import com.ecommerce.models.Product;
import com.ecommerce.core.eventbus.Event;
import com.ecommerce.core.eventbus.EventBus;
import com.ecommerce.core.eventbus.EventType;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class InventoryService {
    private static final InventoryService INSTANCE = new InventoryService();
    private final ProductService productService = ProductService.getInstance();
    private final EventBus eventBus = EventBus.getInstance();

    // Mapping productId -> Lock for logical stock locking (Task 4)
    private final Map<String, ReentrantLock> productLocks = new ConcurrentHashMap<>();

    // Mapping reservationId -> reserved Quantity. In reality, a background thread
    // would expire these (Task 15)
    private final Map<String, Map<String, Integer>> reservations = new ConcurrentHashMap<>();

    private InventoryService() {
    }

    public static InventoryService getInstance() {
        return INSTANCE;
    }

    private ReentrantLock getLockForProduct(String productId) {
        return productLocks.computeIfAbsent(productId, k -> new ReentrantLock());
    }

    public void reserveStock(String reservationId, String productId, int quantity) throws StockAllocationException {
        ReentrantLock lock = getLockForProduct(productId);
        lock.lock();
        try {
            Optional<Product> prodOpt = productService.getProduct(productId);
            if (prodOpt.isEmpty()) {
                throw new StockAllocationException("Product not found: " + productId);
            }
            Product product = prodOpt.get();
            if (product.getStock() < quantity) {
                throw new StockAllocationException("Insufficient stock for product " + product.getName()
                        + " (Requested: " + quantity + ", Available: " + product.getStock() + ")");
            }

            product.setStock(product.getStock() - quantity);

            Map<String, Integer> res = reservations.computeIfAbsent(reservationId, k -> new HashMap<>());
            res.put(productId, res.getOrDefault(productId, 0) + quantity);

            Map<String, Object> payload = new HashMap<>();
            payload.put("productId", productId);
            payload.put("quantity", quantity);
            payload.put("action", "RESERVED");
            eventBus.publish(new Event(EventType.INVENTORY_UPDATED, payload));

        } finally {
            lock.unlock();
        }
    }

    public void releaseReservedStock(String reservationId) {
        Map<String, Integer> res = reservations.remove(reservationId);
        if (res != null) {
            for (Map.Entry<String, Integer> entry : res.entrySet()) {
                String productId = entry.getKey();
                int quantity = entry.getValue();

                ReentrantLock lock = getLockForProduct(productId);
                lock.lock();
                try {
                    Optional<Product> prodOpt = productService.getProduct(productId);
                    if (prodOpt.isPresent()) {
                        Product product = prodOpt.get();
                        product.setStock(product.getStock() + quantity);
                    }
                } finally {
                    lock.unlock();
                }
            }
        }
    }
}
