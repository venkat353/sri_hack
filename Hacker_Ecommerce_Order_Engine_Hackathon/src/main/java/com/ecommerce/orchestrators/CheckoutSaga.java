package com.ecommerce.orchestrators;

import com.ecommerce.models.CartItem;
import com.ecommerce.models.Order;
import com.ecommerce.models.OrderStatus;
import com.ecommerce.core.logger.AuditLogger;
import com.ecommerce.services.CartService;
import com.ecommerce.services.DiscountService;
import com.ecommerce.services.FraudService;
import com.ecommerce.services.InventoryService;
import com.ecommerce.services.OrderService;
import com.ecommerce.services.PaymentService;
import com.ecommerce.exceptions.RollbackException;
import com.ecommerce.exceptions.StockAllocationException;

import java.util.List;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// Task 5: Order Placement Engine & Task 7: Transaction Rollback System
public class CheckoutSaga {
    private static final CheckoutSaga INSTANCE = new CheckoutSaga();

    private final CartService cartService = CartService.getInstance();
    private final InventoryService inventoryService = InventoryService.getInstance();
    private final DiscountService discountService = DiscountService.getInstance();
    private final PaymentService paymentService = PaymentService.getInstance();
    private final OrderService orderService = OrderService.getInstance();
    private final FraudService fraudService = FraudService.getInstance();
    private final AuditLogger auditLogger = AuditLogger.getInstance();

    // Idempotency keys (Task 19)
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

    private CheckoutSaga() {
    }

    public static CheckoutSaga getInstance() {
        return INSTANCE;
    }

    public synchronized Order placeOrder(String userId, String couponCode, String idempotencyKey)
            throws RollbackException {
        if (!processedRequests.add(idempotencyKey)) {
            System.out.println("Idempotency match: Order already processing/processed for key " + idempotencyKey);
            throw new RollbackException("Duplicate order request detected.");
        }

        List<CartItem> cart = cartService.getCart(userId);
        if (cart == null || cart.isEmpty()) {
            throw new RollbackException("Cart is empty.");
        }

        String orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String reservationId = "RES-" + orderId;

        // 1. Calculate totals
        DiscountService.DiscountResult discountResult = discountService.applyDiscountAndCoupons(cart, couponCode);

        // Fraud check (Task 17)
        fraudService.checkFraud(userId, discountResult.finalTotal);

        auditLogger.log("Starting Checkout Saga for order " + orderId + ". Total: $" + discountResult.finalTotal);

        // 2. Lock / Reserve Stock
        for (CartItem item : cart) {
            try {
                inventoryService.reserveStock(reservationId, item.getProductId(), item.getQuantity());
            } catch (StockAllocationException e) {
                // ROLLBACK 1: Stock allocation failed for an item. Release any already
                // reserved.
                inventoryService.releaseReservedStock(reservationId);
                auditLogger.log("Checkout failed for order " + orderId + " due to stock shortage. Rolled back stock.");
                throw new RollbackException("Stock out for " + item.getProductName());
            }
        }

        // 3. Create Order in CREATED state
        Order order = new Order(orderId, userId, cart, discountResult.finalTotal, discountResult.discountAmount,
                discountResult.appliedCoupon);
        orderService.saveOrder(order);

        // Move to pending payment
        orderService.updateOrderStatus(orderId, OrderStatus.PENDING_PAYMENT);

        // 4. Process Payment
        boolean paymentSuccess = paymentService.processPayment(orderId, discountResult.finalTotal);

        if (!paymentSuccess) {
            // ROLLBACK 2: Payment Failed
            orderService.updateOrderStatus(orderId, OrderStatus.FAILED);
            inventoryService.releaseReservedStock(reservationId);
            auditLogger.log("Checkout failed for order " + orderId
                    + " due to payment simulation failure. Rolled back stock & marked FAILED.");
            throw new RollbackException("Payment Failed. Stock restored.");
        }

        // Success!
        orderService.updateOrderStatus(orderId, OrderStatus.PAID);

        // 5. Clear Cart (Atomic operation ends here)
        cartService.clearCart(userId);
        auditLogger.log("Checkout complete for order " + orderId + ".");

        return order;
    }
}
