package com.lbs.coupon.lock;

import com.lbs.coupon.common.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Redis SET NX EX lock with atomic Lua release script to reject concurrent duplicate claims.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RedisClaimLockManager implements ClaimLockManager {

    private static final String KEY_PREFIX = "lbs:claim:lock:";
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public String tryLock(String userId, Long couponId) {
        String key = buildKey(userId, couponId);
        String token = UUID.randomUUID().toString();
        Boolean acquired;
        try {
            acquired = stringRedisTemplate.opsForValue().setIfAbsent(key, token, Duration.ofSeconds(5));
        } catch (Exception ex) {
            // Fail open to DB unique constraint uk_user_coupon_seq if Redis is temporarily unavailable
            log.warn("Redis claim lock unavailable, falling back to DB constraint: {}", ex.getMessage());
            return null;
        }
        if (Boolean.FALSE.equals(acquired)) {
            throw new BusinessException("正在处理中，请勿重复提交");
        }
        return token;
    }

    @Override
    public void unlock(String userId, Long couponId, String token) {
        if (token == null) {
            return;
        }
        try {
            stringRedisTemplate.execute(UNLOCK_SCRIPT, List.of(buildKey(userId, couponId)), token);
        } catch (Exception ex) {
            log.warn("Failed to release Redis claim lock for user {} coupon {}: {}", userId, couponId, ex.getMessage());
        }
    }

    private String buildKey(String userId, Long couponId) {
        return KEY_PREFIX + userId + ":" + couponId;
    }
}
