package com.ecommerce.models;

public class Product {
    private String productId;
    private String name;
    private double price;
    private int stock;

    public Product(String productId, String name, double price, int stock) {
        this.productId = productId;
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    public String getProductId() { return productId; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    
    public synchronized int getStock() { return stock; }
    
    public synchronized void setStock(int stock) { 
        if(stock < 0) throw new IllegalArgumentException("Stock cannot be negative");
        this.stock = stock; 
    }

    @Override
    public String toString() {
        return "Product{" + "id='" + productId + '\'' + ", name='" + name + '\'' +
                ", price=" + price + ", stock=" + stock + '}';
    }
}
