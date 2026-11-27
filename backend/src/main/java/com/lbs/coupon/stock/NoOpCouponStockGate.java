package com.lbs.coupon.stock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * No-op stock gate used when Redis is disabled (default SQLite mode).
 */
@Component
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpCouponStockGate implements CouponStockGate {

    @Override
    public ReserveResult tryReserve(Long couponId, Supplier<Integer> activeRemainingStockLoader) {
        return ReserveResult.BYPASS;
    }

    @Override
    public void release(Long couponId) {
        // no-op
    }

    @Override
    public void markSoldOut(Long couponId) {
        // no-op
    }

    @Override
    public void evict(Long couponId) {
        // no-op
    }
}
