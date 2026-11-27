package com.lbs.coupon.stock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * Redis Lua atomic stock pre-decrement gate with lazy DB warm-up, rollback compensation, and cache eviction.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RedisCouponStockGate implements CouponStockGate {

    private static final String KEY_PREFIX = "lbs:coupon:stock:";
    private static final Duration STOCK_TTL = Duration.ofSeconds(120);

    private static final DefaultRedisScript<Long> RESERVE_SCRIPT = new DefaultRedisScript<>(
            "local v = redis.call('get', KEYS[1]) "
                    + "if not v then return -2 end "
                    + "if tonumber(v) <= 0 then return 0 end "
                    + "redis.call('decr', KEYS[1]) "
                    + "return 1",
            Long.class
    );

    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('exists', KEYS[1]) == 1 then return redis.call('incr', KEYS[1]) end return -1",
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public ReserveResult tryReserve(Long couponId, Supplier<Integer> activeRemainingStockLoader) {
        String key = buildKey(couponId);
        try {
            Long res = stringRedisTemplate.execute(RESERVE_SCRIPT, List.of(key));
            if (Long.valueOf(1L).equals(res)) {
                return ReserveResult.RESERVED;
            }
            if (Long.valueOf(0L).equals(res)) {
                return ReserveResult.SOLD_OUT;
            }
            if (Long.valueOf(-2L).equals(res)) {
                Integer stock = activeRemainingStockLoader.get();
                if (stock == null) {
                    return ReserveResult.BYPASS;
                }
                stringRedisTemplate.opsForValue().setIfAbsent(key, String.valueOf(Math.max(stock, 0)), STOCK_TTL);
                res = stringRedisTemplate.execute(RESERVE_SCRIPT, List.of(key));
                if (Long.valueOf(1L).equals(res)) {
                    return ReserveResult.RESERVED;
                }
                if (Long.valueOf(0L).equals(res)) {
                    return ReserveResult.SOLD_OUT;
                }
            }
            return ReserveResult.BYPASS;
        } catch (Exception ex) {
            log.warn("Redis coupon stock gate unavailable for coupon {}, falling back to DB row lock: {}",
                    couponId, ex.getMessage());
            return ReserveResult.BYPASS;
        }
    }

    @Override
    public void release(Long couponId) {
        try {
            stringRedisTemplate.execute(RELEASE_SCRIPT, List.of(buildKey(couponId)));
        } catch (Exception ex) {
            log.warn("Failed to compensate Redis stock for coupon {}: {}", couponId, ex.getMessage());
        }
    }

    @Override
    public void markSoldOut(Long couponId) {
        try {
            stringRedisTemplate.opsForValue().set(buildKey(couponId), "0", STOCK_TTL);
        } catch (Exception ex) {
            log.warn("Failed to mark Redis stock sold out for coupon {}: {}", couponId, ex.getMessage());
        }
    }

    @Override
    public void evict(Long couponId) {
        try {
            stringRedisTemplate.delete(buildKey(couponId));
        } catch (Exception ex) {
            log.warn("Failed to evict Redis stock key for coupon {}: {}", couponId, ex.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCouponStockChanged(CouponStockChangedEvent event) {
        evict(event.couponId());
    }

    private String buildKey(Long couponId) {
        return KEY_PREFIX + couponId;
    }
}
