package com.lbs.coupon.stock;

/**
 * Domain event published when coupon stock or availability changes in admin operations.
 */
public record CouponStockChangedEvent(Long couponId) {
}
