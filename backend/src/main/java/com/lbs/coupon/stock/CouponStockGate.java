package com.lbs.coupon.stock;

import java.util.function.Supplier;

/**
 * Flash-sale stock pre-decrement gate protecting database row locks from exhausted bursts.
 */
public interface CouponStockGate {

    enum ReserveResult {
        RESERVED,
        SOLD_OUT,
        BYPASS
    }

    ReserveResult tryReserve(Long couponId, Supplier<Integer> activeRemainingStockLoader);

    void release(Long couponId);

    void markSoldOut(Long couponId);

    void evict(Long couponId);
}
