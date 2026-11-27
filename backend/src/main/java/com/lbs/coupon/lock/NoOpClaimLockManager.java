package com.lbs.coupon.lock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * No-op lock manager used in local single-connection SQLite mode.
 */
@Component
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpClaimLockManager implements ClaimLockManager {

    @Override
    public String tryLock(String userId, Long couponId) {
        return "local-noop";
    }

    @Override
    public void unlock(String userId, Long couponId, String token) {
        // no-op
    }
}
