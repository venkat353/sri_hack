package com.ecommerce.services;

import com.ecommerce.models.CartItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CartService {
    private static final CartService INSTANCE = new CartService();
    // Map userId -> List of CartItems
    private final Map<String, List<CartItem>> userCarts = new ConcurrentHashMap<>();

    private CartService() {
    }

    public static CartService getInstance() {
        return INSTANCE;
    }

    public synchronized void addItemToCart(String userId, CartItem item) {
        List<CartItem> cart = userCarts.computeIfAbsent(userId, k -> new ArrayList<>());
        for (CartItem existingItem : cart) {
            if (existingItem.getProductId().equals(item.getProductId())) {
                existingItem.setQuantity(existingItem.getQuantity() + item.getQuantity());
                return;
            }
        }
        cart.add(item);
    }

    public synchronized void removeItemFromCart(String userId, String productId) {
        List<CartItem> cart = userCarts.get(userId);
        if (cart != null) {
            cart.removeIf(item -> item.getProductId().equals(productId));
        }
    }

    public synchronized void updateQuantity(String userId, String productId, int newQuantity) {
        List<CartItem> cart = userCarts.get(userId);
        if (cart != null) {
            for (CartItem item : cart) {
                if (item.getProductId().equals(productId)) {
                    item.setQuantity(newQuantity);
                    break;
                }
            }
        }
    }

    public List<CartItem> getCart(String userId) {
        return userCarts.getOrDefault(userId, new ArrayList<>());
    }

    public synchronized void clearCart(String userId) {
        userCarts.remove(userId);
    }
}
