package com.lbs.coupon.geo;

import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.model.entity.Store;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Redis GEO spatial index locator with RWLock + distributed lock coordination,
 * eviction self-healing, striped sync, and DB fallback.
 */
@Slf4j
@Primary
@Component("redisGeoStoreLocator")
@Order(2)
@ConditionalOnProperty(name = "app.geo.provider", havingValue = "redis")
@RequiredArgsConstructor
public class RedisGeoStoreLocator implements StoreGeoLocator, ApplicationRunner {

    public static final String GEO_KEY = "lbs:stores:geo";
    public static final String READY_KEY = "lbs:stores:geo:ready";
    private static final String WARMUP_LOCK_KEY = "lbs:stores:geo:warmup:lock";
    private static final String STORE_SYNC_LOCK_PREFIX = "lbs:stores:geo:sync:";
    private static final int STRIPE_COUNT = 64;
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;
    private final StoreMapper storeMapper;
    private final DbBoundingBoxGeoLocator dbFallbackLocator;
    private final ReentrantReadWriteLock geoRwLock = new ReentrantReadWriteLock();
    private final Object[] syncStripes = createStripes();

    private static Object[] createStripes() {
        Object[] stripes = new Object[STRIPE_COUNT];
        for (int i = 0; i < STRIPE_COUNT; i++) {
            stripes[i] = new Object();
        }
        return stripes;
    }

    @Override
    public void run(ApplicationArguments args) {
        warmUpGeoIndex(true);
    }

    public void warmUpGeoIndex() {
        warmUpGeoIndex(true);
    }

    private void warmUpGeoIndex(boolean waitIfLocked) {
        geoRwLock.writeLock().lock();
        String lockToken = null;
        String tmpKey = null;
        try {
            String candidateToken = UUID.randomUUID().toString();
            Boolean locked = stringRedisTemplate.opsForValue()
                    .setIfAbsent(WARMUP_LOCK_KEY, candidateToken, Duration.ofSeconds(15));
            if (Boolean.TRUE.equals(locked)) {
                lockToken = candidateToken;
            } else {
                if (!waitIfLocked) {
                    return;
                }
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
                while (System.nanoTime() < deadline) {
                    if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(READY_KEY))) {
                        return;
                    }
                    Thread.sleep(50L);
                }
                return;
            }

            List<Store> activeStores = storeMapper.findAllActive();
            if (activeStores.isEmpty()) {
                stringRedisTemplate.delete(GEO_KEY);
                stringRedisTemplate.opsForValue().set(READY_KEY, "0");
                log.info("Redis GEO warm-up completed: 0 active stores");
                return;
            }
            Map<String, Point> points = new HashMap<>();
            for (Store store : activeStores) {
                points.put(String.valueOf(store.getId()), new Point(store.getLng(), store.getLat()));
            }
            tmpKey = GEO_KEY + ":tmp:" + UUID.randomUUID();
            stringRedisTemplate.opsForGeo().add(tmpKey, points);
            stringRedisTemplate.rename(tmpKey, GEO_KEY);
            tmpKey = null;
            stringRedisTemplate.opsForValue().set(READY_KEY, String.valueOf(activeStores.size()));
            log.info("Redis GEO warm-up completed: {} active stores indexed into {}", activeStores.size(), GEO_KEY);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            if (tmpKey != null) {
                try {
                    stringRedisTemplate.delete(tmpKey);
                } catch (Exception ignored) {
                    // Best-effort cleanup of temp key
                }
            }
            log.warn("Redis GEO warm-up failed, queries will fall back to DB until Redis recovers: {}", ex.getMessage());
        } finally {
            if (lockToken != null) {
                releaseDistributedLock(WARMUP_LOCK_KEY, lockToken);
            }
            geoRwLock.writeLock().unlock();
        }
    }

    private void ensureReady() {
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(READY_KEY))) {
            return;
        }
        warmUpGeoIndex(true);
        if (!Boolean.TRUE.equals(stringRedisTemplate.hasKey(READY_KEY))) {
            throw new IllegalStateException("Redis GEO index unavailable");
        }
    }

    @Override
    public List<GeoStoreMatch> findNearbyActiveStores(double lat, double lng, double radiusKm) {
        try {
            ensureReady();
            Circle within = new Circle(new Point(lng, lat), new Distance(radiusKm, Metrics.KILOMETERS));
            RedisGeoCommands.GeoRadiusCommandArgs args = RedisGeoCommands.GeoRadiusCommandArgs
                    .newGeoRadiusArgs()
                    .includeDistance()
                    .sortAscending();
            GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                    stringRedisTemplate.opsForGeo().radius(GEO_KEY, within, args);

            if (results == null || results.getContent().isEmpty()) {
                return List.of();
            }

            List<Long> matchedIds = new ArrayList<>();
            Map<Long, Double> distanceById = new HashMap<>();
            for (GeoResult<RedisGeoCommands.GeoLocation<String>> item : results.getContent()) {
                Long storeId = Long.valueOf(item.getContent().getName());
                double meters = Math.round(item.getDistance().getValue() * 1000.0 * 10.0) / 10.0;
                matchedIds.add(storeId);
                distanceById.put(storeId, meters);
            }

            Map<Long, Store> activeStoreMap = storeMapper.findByIds(matchedIds).stream()
                    .filter(s -> "ACTIVE".equals(s.getStatus()))
                    .collect(Collectors.toMap(Store::getId, Function.identity()));

            return matchedIds.stream()
                    .map(id -> {
                        Store store = activeStoreMap.get(id);
                        return store == null ? null : new GeoStoreMatch(store, distanceById.get(id));
                    })
                    .filter(m -> m != null && m.distanceMeters() <= radiusKm * 1000.0)
                    .sorted(Comparator.comparingDouble(GeoStoreMatch::distanceMeters)
                            .thenComparing(m -> m.store().getId()))
                    .toList();
        } catch (Exception ex) {
            log.warn("Redis GEO query failed, falling back to DB locator: {}", ex.getMessage());
            return dbFallbackLocator.findNearbyActiveStores(lat, lng, radiusKm);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onStoreGeoChanged(StoreGeoChangedEvent event) {
        try {
            // Never mark a partial single-store index as READY when Redis was cleared/evicted
            if (!Boolean.TRUE.equals(stringRedisTemplate.hasKey(READY_KEY))) {
                warmUpGeoIndex(true);
                return;
            }
        } catch (Exception ex) {
            log.warn("Failed to check Redis GEO ready key before syncing store {}: {}", event.storeId(), ex.getMessage());
            return;
        }

        geoRwLock.readLock().lock();
        try {
            Object stripe = syncStripes[Math.floorMod(Long.hashCode(event.storeId()), STRIPE_COUNT)];
            synchronized (stripe) {
                String storeLockKey = STORE_SYNC_LOCK_PREFIX + event.storeId();
                String lockToken = acquireStoreSyncLock(storeLockKey);
                try {
                    String member = String.valueOf(event.storeId());
                    Store store = storeMapper.findById(event.storeId());
                    if (store != null && "ACTIVE".equals(store.getStatus())) {
                        stringRedisTemplate.opsForGeo().add(GEO_KEY, new Point(store.getLng(), store.getLat()), member);
                    } else {
                        stringRedisTemplate.opsForGeo().remove(GEO_KEY, member);
                    }
                } finally {
                    if (lockToken != null) {
                        releaseDistributedLock(storeLockKey, lockToken);
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to sync store {} to Redis GEO: {}", event.storeId(), ex.getMessage());
        } finally {
            geoRwLock.readLock().unlock();
        }
    }

    @Scheduled(fixedDelayString = "${app.geo.reconcile-ms:300000}", initialDelayString = "${app.geo.reconcile-ms:300000}")
    public void scheduledReconcile() {
        warmUpGeoIndex(false);
    }

    private String acquireStoreSyncLock(String lockKey) {
        String token = UUID.randomUUID().toString();
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(300L);
        while (true) {
            try {
                Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, token, Duration.ofSeconds(5));
                if (Boolean.TRUE.equals(locked)) {
                    return token;
                }
            } catch (Exception ex) {
                return null;
            }
            if (System.nanoTime() >= deadline) {
                return null;
            }
            try {
                Thread.sleep(25L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
    }

    private void releaseDistributedLock(String lockKey, String token) {
        try {
            stringRedisTemplate.execute(UNLOCK_SCRIPT, List.of(lockKey), token);
        } catch (Exception ex) {
            log.debug("Failed to unlock Redis key {}: {}", lockKey, ex.getMessage());
        }
    }
}
