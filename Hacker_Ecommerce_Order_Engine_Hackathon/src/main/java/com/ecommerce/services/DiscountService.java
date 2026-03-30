package com.ecommerce.services;

import com.ecommerce.models.CartItem;
import java.util.List;

public class DiscountService {
    private static final DiscountService INSTANCE = new DiscountService();

    private DiscountService() {
    }

    public static DiscountService getInstance() {
        return INSTANCE;
    }

    public static class DiscountResult {
        public double finalTotal;
        public double discountAmount;
        public String appliedCoupon;

        public DiscountResult(double f, double d, String c) {
            this.finalTotal = f;
            this.discountAmount = d;
            this.appliedCoupon = c;
        }
    }

    public DiscountResult applyDiscountAndCoupons(List<CartItem> cart, String couponCode) {
        double total = 0;
        double itemDiscounts = 0;

        for (CartItem item : cart) {
            double itemTotal = item.getTotal();
            // Quantity > 3 (same product) -> extra 5% off on this product
            if (item.getQuantity() > 3) {
                double discount = itemTotal * 0.05;
                itemDiscounts += discount;
            }
            total += itemTotal;
        }

        double subTotal = total - itemDiscounts;
        double generalDiscount = 0;

        // Total > 1000 -> 10% discount
        if (subTotal > 1000) {
            generalDiscount = subTotal * 0.10;
        }

        double currentTotal = subTotal - generalDiscount;
        double couponDiscount = 0;
        String appliedCoupon = null;

        // Apply coupon code
        if (couponCode != null && !couponCode.isEmpty()) {
            if ("SAVE10".equalsIgnoreCase(couponCode)) {
                couponDiscount = currentTotal * 0.10;
                appliedCoupon = "SAVE10";
            } else if ("FLAT200".equalsIgnoreCase(couponCode)) {
                if (currentTotal >= 200) {
                    couponDiscount = 200;
                    appliedCoupon = "FLAT200";
                } else {
                    System.out.println("FLAT200 cannot be applied (minimum value 200 not met)");
                }
            } else {
                System.out.println("Invalid coupon code: " + couponCode);
            }
        }

        double finalTotal = currentTotal - couponDiscount;
        double totalDiscountAmount = itemDiscounts + generalDiscount + couponDiscount;

        return new DiscountResult(finalTotal, totalDiscountAmount, appliedCoupon);
    }
}
