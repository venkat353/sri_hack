package com.ecommerce;

import com.ecommerce.models.CartItem;
import com.ecommerce.models.Order;
import com.ecommerce.models.Product;
import com.ecommerce.services.*;
import com.ecommerce.orchestrators.CheckoutSaga;
import com.ecommerce.core.logger.AuditLogger;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final ProductService productService = ProductService.getInstance();
    private static final CartService cartService = CartService.getInstance();
    private static final OrderService orderService = OrderService.getInstance();
    private static final PaymentService paymentService = PaymentService.getInstance();
    private static final CheckoutSaga checkoutSaga = CheckoutSaga.getInstance();
    private static final AuditLogger auditLogger = AuditLogger.getInstance();

    private static String currentUserId = "USER_1"; // Default simple user context

    public static void main(String[] args) {
        System.out.println("Initializing Distributed E-Commerce Order Engine...");
        seedData();

        while (true) {
            printMenu();
            System.out.print("Select an option: ");
            String input = scanner.nextLine();
            int choice = -1;
            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input.");
                continue;
            }

            try {
                switch (choice) {
                    case 1:
                        addProduct();
                        break;
                    case 2:
                        viewProducts();
                        break;
                    case 3:
                        addToCart();
                        break;
                    case 4:
                        removeFromCart();
                        break;
                    case 5:
                        viewCart();
                        break;
                    case 6:
                        applyCoupon();
                        break; // Just checks discount calculation
                    case 7:
                        placeOrder();
                        break;
                    case 8:
                        cancelOrder();
                        break;
                    case 9:
                        viewOrders();
                        break;
                    case 10:
                        lowStockAlert();
                        break;
                    case 11:
                        returnProduct();
                        break;
                    case 12:
                        simulateConcurrentUsers();
                        break;
                    case 13:
                        viewLogs();
                        break;
                    case 14:
                        triggerFailureMode();
                        break;
                    case 0:
                        System.out.println("Exiting system...");
                        return;
                    default:
                        System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void seedData() {
        productService.addProduct(new Product("P1", "Laptop", 1200.0, 10));
        productService.addProduct(new Product("P2", "Phone", 800.0, 50));
        productService.addProduct(new Product("P3", "Headphones", 150.0, 5));
    }

    private static void printMenu() {
        System.out.println("\n--- Distributed E-Commerce CLI ---");
        System.out.println("Logged in as: " + currentUserId);
        System.out.println("1. Add Product");
        System.out.println("2. View Products");
        System.out.println("3. Add to Cart");
        System.out.println("4. Remove from Cart");
        System.out.println("5. View Cart");
        System.out.println("6. Check Coupon/Discount Info");
        System.out.println("7. Place Order");
        System.out.println("8. Cancel Order");
        System.out.println("9. View Orders");
        System.out.println("10. Low Stock Alert");
        System.out.println("11. Return Product");
        System.out.println("12. Simulate Concurrent Users");
        System.out.println("13. View Logs");
        System.out.println("14. Trigger Payment Failure Mode");
        System.out.println("0. Exit");
    }

    private static void addProduct() {
        System.out.print("Enter Product ID: ");
        String id = scanner.nextLine();
        System.out.print("Enter Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Price: ");
        double price = Double.parseDouble(scanner.nextLine());
        System.out.print("Enter Stock: ");
        int stock = Integer.parseInt(scanner.nextLine());

        try {
            productService.addProduct(new Product(id, name, price, stock));
            System.out.println("Product added successfully.");
        } catch (IllegalArgumentException e) {
            System.out.println("Failed: " + e.getMessage());
        }
    }

    private static void viewProducts() {
        List<Product> products = productService.getAllProducts();
        for (Product p : products) {
            System.out.println(p);
        }
    }

    private static void addToCart() {
        System.out.print("Enter Product ID: ");
        String id = scanner.nextLine();
        Optional<Product> prodOpt = productService.getProduct(id);

        if (prodOpt.isEmpty()) {
            System.out.println("Product not found.");
            return;
        }
        Product p = prodOpt.get();

        System.out.print("Enter Quantity: ");
        int qty = Integer.parseInt(scanner.nextLine());

        if (p.getStock() < qty) {
            System.out.println("Cannot add to cart. Only " + p.getStock() + " left in stock.");
            return;
        }

        cartService.addItemToCart(currentUserId, new CartItem(p.getProductId(), p.getName(), qty, p.getPrice()));
        System.out.println("Added to cart.");
        auditLogger.log(currentUserId + " added " + p.getProductId() + " qty=" + qty + " to cart.");
    }

    private static void removeFromCart() {
        System.out.print("Enter Product ID to remove: ");
        String id = scanner.nextLine();
        cartService.removeItemFromCart(currentUserId, id);
        System.out.println("Item removed if it existed.");
        auditLogger.log(currentUserId + " removed " + id + " from cart.");
    }

    private static void viewCart() {
        List<CartItem> cart = cartService.getCart(currentUserId);
        if (cart.isEmpty()) {
            System.out.println("Cart is empty.");
        } else {
            for (CartItem item : cart) {
                System.out.println(item.getProductId() + " - " + item.getProductName() + " | Qty: " + item.getQuantity()
                        + " | Price: $" + item.getPrice() + " | Total: $" + item.getTotal());
            }
        }
    }

    private static void applyCoupon() {
        System.out.println("Available coupons: SAVE10 (10% off), FLAT200 ($200 off if total >= $200)");
        System.out.println("Note: Coupon will be actually applied during Place Order step.");
    }

    private static void placeOrder() {
        System.out.print("Enter coupon code (or press Enter to skip): ");
        String couponCode = scanner.nextLine();
        String idempotencyKey = UUID.randomUUID().toString(); // Simulating a unique request ID from frontend

        try {
            Order order = checkoutSaga.placeOrder(currentUserId, couponCode.trim(), idempotencyKey);
            System.out.println("Order Placed Successfully! Order ID: " + order.getOrderId());
        } catch (Exception e) {
            System.out.println("Order Placement Failed: " + e.getMessage());
        }
    }

    private static void cancelOrder() {
        System.out.print("Enter Order ID to cancel: ");
        String orderId = scanner.nextLine();
        if (orderService.cancelOrder(orderId)) {
            System.out.println("Order cancelled successfully.");
        } else {
            System.out.println("Detailed cancellation rules prevented this action or order not found.");
        }
    }

    private static void viewOrders() {
        List<Order> orders = orderService.getOrdersByUser(currentUserId);
        for (Order o : orders) {
            System.out.println(o);
        }
    }

    private static void lowStockAlert() {
        productService.checkLowStockAlerts();
    }

    private static void returnProduct() {
        System.out.print("Enter Order ID: ");
        String orderId = scanner.nextLine();
        System.out.print("Enter Product ID to return: ");
        String productId = scanner.nextLine();
        System.out.print("Enter Quantity: ");
        int qty = Integer.parseInt(scanner.nextLine());

        if (orderService.returnProduct(orderId, productId, qty)) {
            System.out.println("Return processed.");
        } else {
            System.out.println("Return failed.");
        }
    }

    private static void simulateConcurrentUsers() {
        System.out.println("Simulating Concurrency: 5 users trying to buy the last 5 limited edition items.");
        String limitedProductId = "P_LIM";
        productService.addProduct(new Product(limitedProductId, "Limited Edition Watch", 500.0, 5));

        int numUsers = 10; // 10 users want to buy 3 items each. Only one should succeed safely without
                           // negative stock.
        CountDownLatch latch = new CountDownLatch(numUsers);

        for (int i = 0; i < numUsers; i++) {
            final String uId = "CONC_USER_" + i;
            new Thread(() -> {
                try {
                    cartService.addItemToCart(uId, new CartItem(limitedProductId, "Limited Edition Watch", 3, 500.0));
                    String key = UUID.randomUUID().toString();
                    checkoutSaga.placeOrder(uId, null, key);
                } catch (Exception e) {
                    // System.out.println(uId + " failed to checkout: " + e.getMessage());
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        try {
            latch.await();
            System.out.println("Concurrency simulation complete.");
            System.out.println("Check final stock for " + limitedProductId + ": "
                    + productService.getProduct(limitedProductId).get().getStock());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void viewLogs() {
        auditLogger.printLogs();
    }

    private static void triggerFailureMode() {
        System.out.print("Force Payment Failures? (true/false): ");
        boolean fail = Boolean.parseBoolean(scanner.nextLine());
        paymentService.setForceFailure(fail);
        System.out.println("Payment failure mode set to: " + fail);
    }
}
