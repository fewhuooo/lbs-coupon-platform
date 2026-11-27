package com.lbs.coupon.lock;

/**
 * Distributed anti-abuse lock abstraction for concurrent coupon claiming.
 */
public interface ClaimLockManager {

    String tryLock(String userId, Long couponId);

    void unlock(String userId, Long couponId, String token);
}
