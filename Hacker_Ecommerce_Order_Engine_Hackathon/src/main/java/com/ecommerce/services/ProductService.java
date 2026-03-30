package com.ecommerce.services;

import com.ecommerce.models.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ProductService {
    private static final ProductService INSTANCE = new ProductService();
    private final Map<String, Product> productCatalog = new ConcurrentHashMap<>();

    private ProductService() {
    }

    public static ProductService getInstance() {
        return INSTANCE;
    }

    public synchronized void addProduct(Product product) {
        if (productCatalog.containsKey(product.getProductId())) {
            throw new IllegalArgumentException("Product ID must be unique: " + product.getProductId());
        }
        productCatalog.put(product.getProductId(), product);
    }

    public Optional<Product> getProduct(String productId) {
        return Optional.ofNullable(productCatalog.get(productId));
    }

    public List<Product> getAllProducts() {
        return new ArrayList<>(productCatalog.values());
    }

    public void checkLowStockAlerts() {
        System.out.println("--- Low Stock Alert ---");
        for (Product product : productCatalog.values()) {
            if (product.getStock() < 10) {
                System.out.println("ALERT: " + product.getName() + " (ID: " + product.getProductId()
                        + ") has low stock: " + product.getStock());
            }
        }
        System.out.println("-----------------------");
    }
}
