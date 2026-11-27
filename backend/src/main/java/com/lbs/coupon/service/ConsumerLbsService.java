package com.lbs.coupon.service;

import com.lbs.coupon.common.BusinessException;
import com.lbs.coupon.common.TimeUtils;
import com.lbs.coupon.geo.GeoStoreMatch;
import com.lbs.coupon.geo.GeoUtils;
import com.lbs.coupon.geo.StoreGeoLocator;
import com.lbs.coupon.lock.ClaimLockManager;
import com.lbs.coupon.mapper.CouponMapper;
import com.lbs.coupon.mapper.ProductMapper;
import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.mapper.UserCouponMapper;
import com.lbs.coupon.model.dto.ClaimCouponRequest;
import com.lbs.coupon.model.entity.Coupon;
import com.lbs.coupon.model.entity.Product;
import com.lbs.coupon.model.entity.Store;
import com.lbs.coupon.model.entity.UserCoupon;
import com.lbs.coupon.model.enums.EntityStatus;
import com.lbs.coupon.model.enums.ScopeType;
import com.lbs.coupon.model.enums.UserCouponStatus;
import com.lbs.coupon.model.vo.NearbyCouponVO;
import com.lbs.coupon.model.vo.NearbyQueryResultVO;
import com.lbs.coupon.model.vo.StoreWithDistanceVO;
import com.lbs.coupon.model.vo.UserCouponVO;
import com.lbs.coupon.stock.CouponStockGate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConsumerLbsService {

    private final StoreGeoLocator storeGeoLocator;
    private final StoreMapper storeMapper;
    private final ProductMapper productMapper;
    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final ClaimLockManager claimLockManager;
    private final CouponStockGate couponStockGate;
    private final TransactionTemplate transactionTemplate;

    public NearbyQueryResultVO queryNearbyCoupons(double lat, double lng, double radiusKm, String userId) {
        validateCoordinates(lat, lng, radiusKm);

        // Pluggable two-phase or Redis GEO store lookup for strict <= radiusKm active stores
        List<GeoStoreMatch> nearbyMatches = storeGeoLocator.findNearbyActiveStores(lat, lng, radiusKm);
        List<StoreWithDistanceVO> nearbyStoreVos = nearbyMatches.stream()
                .map(m -> toStoreDistanceVo(m.store(), m.distanceMeters(), true))
                .toList();

        Map<Long, Double> nearbyDistMap = nearbyMatches.stream()
                .collect(Collectors.toMap(
                        m -> m.store().getId(),
                        GeoStoreMatch::distanceMeters,
                        Math::min));

        // Annotate all ACTIVE stores keeping inRange synchronized with nearbyMatches snapshot
        List<Store> allActiveStores = storeMapper.findAllActive();
        List<StoreWithDistanceVO> allStoreVos = allActiveStores.stream()
                .map(s -> {
                    Double matchedDist = nearbyDistMap.get(s.getId());
                    double dist = matchedDist != null
                            ? matchedDist
                            : GeoUtils.haversineDistanceMeters(lat, lng, s.getLat(), s.getLng());
                    return toStoreDistanceVo(s, dist, matchedDist != null);
                })
                .sorted(Comparator.comparingDouble(StoreWithDistanceVO::getDistanceMeters)
                        .thenComparing(StoreWithDistanceVO::getId))
                .toList();

        NearbyQueryResultVO result = new NearbyQueryResultVO();
        result.setUserLat(lat);
        result.setUserLng(lng);
        result.setRadiusKm(radiusKm);
        result.setAllStores(allStoreVos);
        result.setNearbyStores(nearbyStoreVos);

        if (nearbyMatches.isEmpty()) {
            result.setCoupons(List.of());
            return result;
        }

        String now = TimeUtils.nowStr();
        List<Coupon> activeCoupons = couponMapper.findActiveValid(now);
        if (activeCoupons.isEmpty()) {
            result.setCoupons(List.of());
            return result;
        }

        List<Long> couponIds = activeCoupons.stream().map(Coupon::getId).toList();
        Map<Long, Set<Long>> storeScopeMap = loadMappingSet(couponMapper.findAllCouponStoreMappings(couponIds));
        Map<Long, List<Long>> productScopeMap = loadMappingList(couponMapper.findAllCouponProductMappings(couponIds));

        List<Product> allActiveProducts = productMapper.findAllActive();
        Map<Long, Product> activeProductById = allActiveProducts.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Map<Long, Integer> userClaimMap = (userId == null || userId.isBlank())
                ? Collections.emptyMap()
                : userCouponMapper.countByUserGroupedByCoupon(userId.trim()).stream()
                        .collect(Collectors.toMap(
                                UserCouponMapper.CouponCountRow::getCouponId,
                                UserCouponMapper.CouponCountRow::getCnt));

        List<NearbyCouponVO> matchedCoupons = new ArrayList<>();
        for (Coupon coupon : activeCoupons) {
            List<GeoStoreMatch> eligibleNearbyStores;
            int totalBoundStoreCount;

            if (ScopeType.ALL.name().equals(coupon.getStoreScope())) {
                eligibleNearbyStores = nearbyMatches;
                totalBoundStoreCount = allActiveStores.size();
            } else {
                Set<Long> boundStoreIds = storeScopeMap.getOrDefault(coupon.getId(), Collections.emptySet());
                totalBoundStoreCount = boundStoreIds.size();
                eligibleNearbyStores = nearbyMatches.stream()
                        .filter(m -> boundStoreIds.contains(m.store().getId()))
                        .toList();
            }

            if (eligibleNearbyStores.isEmpty()) {
                continue;
            }

            List<Product> applicableProducts;
            if (ScopeType.ALL.name().equals(coupon.getProductScope())) {
                applicableProducts = allActiveProducts;
            } else {
                List<Long> pIds = productScopeMap.getOrDefault(coupon.getId(), Collections.emptyList());
                applicableProducts = pIds.stream()
                        .map(activeProductById::get)
                        .filter(p -> p != null)
                        .toList();
                // Hide coupons whose bound products are all inactive
                if (applicableProducts.isEmpty()) {
                    continue;
                }
            }

            // Deduplicate by coupon_id: pick nearest matched store while listing all matched nearby stores
            List<StoreWithDistanceVO> matchedStoreVos = eligibleNearbyStores.stream()
                    .map(m -> toStoreDistanceVo(m.store(), m.distanceMeters(), true))
                    .toList();
            StoreWithDistanceVO nearest = matchedStoreVos.get(0);

            int userClaimedCount = userClaimMap.getOrDefault(coupon.getId(), 0);
            boolean claimable = true;
            String unclaimableReason = null;
            if (coupon.getRemainingStock() <= 0) {
                claimable = false;
                unclaimableReason = "SOLD_OUT";
            } else if (userClaimedCount >= coupon.getPerUserLimit()) {
                claimable = false;
                unclaimableReason = "LIMIT_REACHED";
            }

            NearbyCouponVO vo = new NearbyCouponVO();
            vo.setId(coupon.getId());
            vo.setTitle(coupon.getTitle());
            vo.setDescription(coupon.getDescription());
            vo.setCouponType(coupon.getCouponType());
            vo.setThresholdAmount(coupon.getThresholdAmount());
            vo.setDiscountValue(coupon.getDiscountValue());
            vo.setTotalStock(coupon.getTotalStock());
            vo.setRemainingStock(coupon.getRemainingStock());
            vo.setPerUserLimit(coupon.getPerUserLimit());
            vo.setStartTime(coupon.getStartTime());
            vo.setEndTime(coupon.getEndTime());
            vo.setStatus(coupon.getStatus());
            vo.setStoreScope(coupon.getStoreScope());
            vo.setProductScope(coupon.getProductScope());
            vo.setNearestStore(nearest);
            vo.setNearestDistanceMeters(nearest.getDistanceMeters());
            vo.setMatchedStoreCount(matchedStoreVos.size());
            vo.setTotalBoundStoreCount(totalBoundStoreCount);
            vo.setMatchedStores(matchedStoreVos);
            vo.setApplicableProducts(applicableProducts);
            vo.setUserClaimedCount(userClaimedCount);
            vo.setClaimable(claimable);
            vo.setUnclaimableReason(unclaimableReason);
            matchedCoupons.add(vo);
        }

        matchedCoupons.sort(Comparator.comparing(NearbyCouponVO::getClaimable, Comparator.reverseOrder())
                .thenComparingDouble(NearbyCouponVO::getNearestDistanceMeters)
                .thenComparing(NearbyCouponVO::getId, Comparator.reverseOrder()));
        result.setCoupons(matchedCoupons);
        return result;
    }

    public UserCouponVO claimCoupon(Long couponId, ClaimCouponRequest req) {
        double radiusKm = req.getRadiusKm() == null ? 5.0 : req.getRadiusKm();
        validateCoordinates(req.getLat(), req.getLng(), radiusKm);
        String userId = req.getUserId().trim();
        String idempotencyKey = (req.getIdempotencyKey() == null || req.getIdempotencyKey().isBlank())
                ? null
                : req.getIdempotencyKey().trim();

        // Pre-lock idempotency fast-path
        if (idempotencyKey != null) {
            UserCouponVO existing = findAndVerifyIdempotentRecord(userId, couponId, idempotencyKey);
            if (existing != null) {
                enrichUserCouponScopeNames(List.of(existing));
                return existing;
            }
        }

        // Perform Redis GEO / candidate lookup OUTSIDE DB write transaction
        List<GeoStoreMatch> nearbyMatches = storeGeoLocator.findNearbyActiveStores(req.getLat(), req.getLng(), radiusKm);
        if (nearbyMatches.isEmpty()) {
            throw new BusinessException("当前位置附近 " + formatRadius(radiusKm) + " 公里内没有可用门店，暂不可领取");
        }

        // Acquire Redis distributed lock BEFORE reserving stock & starting transaction
        String lockToken = claimLockManager.tryLock(userId, couponId);
        Long claimedId;
        try {
            if (idempotencyKey != null) {
                UserCouponVO existingAfterLock = findAndVerifyIdempotentRecord(userId, couponId, idempotencyKey);
                if (existingAfterLock != null) {
                    enrichUserCouponScopeNames(List.of(existingAfterLock));
                    return existingAfterLock;
                }
            }

            CouponStockGate.ReserveResult reserveResult = couponStockGate.tryReserve(couponId, () -> {
                Coupon c = couponMapper.findById(couponId);
                if (c == null || !EntityStatus.ACTIVE.name().equals(c.getStatus())) {
                    return null;
                }
                return c.getRemainingStock();
            });
            if (reserveResult == CouponStockGate.ReserveResult.SOLD_OUT) {
                throw new BusinessException("优惠券已被领完");
            }

            boolean reserved = (reserveResult == CouponStockGate.ReserveResult.RESERVED);
            boolean committedNewClaim = false;
            try {
                ClaimTxResult txResult = transactionTemplate.execute(
                        status -> doClaimInTransaction(couponId, userId, idempotencyKey, req, nearbyMatches, radiusKm));
                committedNewClaim = txResult.newlyInserted();
                claimedId = txResult.userCouponId();
            } catch (BusinessException ex) {
                if (reserved && "优惠券已被领完".equals(ex.getMessage())) {
                    couponStockGate.markSoldOut(couponId);
                    reserved = false;
                }
                throw ex;
            } catch (DataIntegrityViolationException ex) {
                if (idempotencyKey != null) {
                    UserCouponVO replay = findAndVerifyIdempotentRecord(userId, couponId, idempotencyKey);
                    if (replay != null) {
                        enrichUserCouponScopeNames(List.of(replay));
                        return replay;
                    }
                }
                throw new BusinessException(409, "领取过于频繁或已达到领取上限");
            } finally {
                if (reserved && !committedNewClaim) {
                    couponStockGate.release(couponId);
                }
            }
        } finally {
            claimLockManager.unlock(userId, couponId, lockToken);
        }

        UserCouponVO vo = userCouponMapper.findVoById(claimedId);
        enrichUserCouponScopeNames(List.of(vo));
        return vo;
    }

    private UserCouponVO findAndVerifyIdempotentRecord(String userId, Long couponId, String idempotencyKey) {
        UserCouponVO existing = userCouponMapper.findVoByIdempotencyKey(userId, idempotencyKey);
        if (existing != null) {
            if (!Objects.equals(existing.getCouponId(), couponId)) {
                throw new BusinessException(409, "幂等键已用于其他优惠券，请勿跨券复用");
            }
            return existing;
        }
        return null;
    }

    private record ClaimTxResult(Long userCouponId, boolean newlyInserted) {
    }

    private ClaimTxResult doClaimInTransaction(
            Long couponId,
            String userId,
            String idempotencyKey,
            ClaimCouponRequest req,
            List<GeoStoreMatch> nearbyMatches,
            double radiusKm) {
        // Must be the first SQL statement so InnoDB locks the coupon row before creating a Read View
        Coupon coupon = couponMapper.findByIdForUpdate(couponId);
        if (coupon == null) {
            throw new BusinessException(404, "优惠券不存在");
        }
        if (!EntityStatus.ACTIVE.name().equals(coupon.getStatus())) {
            throw new BusinessException("该优惠券已下架");
        }
        String now = TimeUtils.nowStr();
        if (now.compareTo(coupon.getStartTime()) < 0 || now.compareTo(coupon.getEndTime()) > 0) {
            throw new BusinessException("当前不在优惠券有效领取时间内");
        }

        if (idempotencyKey != null) {
            UserCouponVO existingIdem = findAndVerifyIdempotentRecord(userId, couponId, idempotencyKey);
            if (existingIdem != null) {
                return new ClaimTxResult(existingIdem.getId(), false);
            }
        }

        if (ScopeType.SELECTED.name().equals(coupon.getProductScope())) {
            List<Long> boundProductIds = couponMapper.findProductIdsByCouponId(couponId);
            boolean hasActiveProduct = !boundProductIds.isEmpty() && productMapper.findByIds(boundProductIds).stream()
                    .anyMatch(p -> EntityStatus.ACTIVE.name().equals(p.getStatus()));
            if (!hasActiveProduct) {
                throw new BusinessException("该优惠券暂无可用在售商品，暂不可领取");
            }
        }

        // Re-verify candidate nearby stores against live DB rows inside transaction (no Redis I/O)
        List<GeoStoreMatch> scopedCandidates;
        if (ScopeType.ALL.name().equals(coupon.getStoreScope())) {
            scopedCandidates = nearbyMatches;
        } else {
            Set<Long> boundStoreIds = new HashSet<>(couponMapper.findStoreIdsByCouponId(couponId));
            scopedCandidates = nearbyMatches.stream()
                    .filter(m -> boundStoreIds.contains(m.store().getId()))
                    .toList();
        }
        List<Long> candidateIds = scopedCandidates.stream()
                .map(m -> m.store().getId())
                .distinct()
                .toList();
        if (candidateIds.isEmpty()) {
            throw new BusinessException("当前位置附近 " + formatRadius(radiusKm) + " 公里内没有可用门店，暂不可领取");
        }

        double maxMeters = radiusKm * 1000.0;
        Map<Long, Store> liveStoreMap = storeMapper.findByIds(candidateIds).stream()
                .filter(s -> EntityStatus.ACTIVE.name().equals(s.getStatus()))
                .collect(Collectors.toMap(Store::getId, Function.identity()));
        GeoStoreMatch nearestMatch = candidateIds.stream()
                .map(liveStoreMap::get)
                .filter(Objects::nonNull)
                .map(liveStore -> new GeoStoreMatch(
                        liveStore,
                        GeoUtils.haversineDistanceMeters(req.getLat(), req.getLng(), liveStore.getLat(), liveStore.getLng())))
                .filter(match -> match.distanceMeters() <= maxMeters)
                .min(Comparator.comparingDouble(GeoStoreMatch::distanceMeters)
                        .thenComparing(m -> m.store().getId()))
                .orElse(null);
        if (nearestMatch == null) {
            throw new BusinessException("当前位置附近 " + formatRadius(radiusKm) + " 公里内没有可用门店，暂不可领取");
        }

        int claimed = userCouponMapper.countByUserAndCoupon(userId, couponId);
        int nextSeq = claimed + 1;
        if (nextSeq > coupon.getPerUserLimit()) {
            throw new BusinessException("已达到领取上限（每人限领 " + coupon.getPerUserLimit() + " 张）");
        }

        int updated = couponMapper.decrementStockAtomically(couponId, coupon.getVersion(), now);
        if (updated == 0) {
            if (coupon.getRemainingStock() <= 0) {
                throw new BusinessException("优惠券已被领完");
            }
            throw new BusinessException(409, "优惠券状态已变更，请重试");
        }

        UserCoupon record = new UserCoupon();
        record.setUserId(userId);
        record.setCouponId(couponId);
        record.setClaimSeq(nextSeq);
        record.setIdempotencyKey(idempotencyKey);
        // Persist immutable coupon rule snapshot at claim time
        record.setCouponTitle(coupon.getTitle());
        record.setCouponType(coupon.getCouponType());
        record.setThresholdAmount(coupon.getThresholdAmount());
        record.setDiscountValue(coupon.getDiscountValue());
        record.setStartTime(coupon.getStartTime());
        record.setEndTime(coupon.getEndTime());
        record.setMatchedStoreId(nearestMatch.store().getId());
        record.setMatchedStoreName(nearestMatch.store().getName());
        record.setMatchedDistanceM(nearestMatch.distanceMeters());
        record.setStatus(UserCouponStatus.UNUSED.name());
        record.setClaimedAt(now);
        record.setUsedAt(null);
        userCouponMapper.insert(record);

        return new ClaimTxResult(record.getId(), true);
    }

    public List<UserCouponVO> getMyCoupons(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BusinessException("userId 不能为空");
        }
        List<UserCouponVO> list = userCouponMapper.findByUserId(userId.trim());
        enrichUserCouponScopeNames(list);
        return list;
    }

    public List<UserCouponVO> getRecentClaimRecords(int limit) {
        List<UserCouponVO> list = userCouponMapper.findAllRecent(Math.max(1, Math.min(limit, 200)));
        enrichUserCouponScopeNames(list);
        return list;
    }

    public UserCouponVO useCoupon(Long userCouponId, String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BusinessException("userId 不能为空");
        }
        String trimmedUserId = userId.trim();
        transactionTemplate.executeWithoutResult(status -> {
            UserCouponVO existing = userCouponMapper.findVoById(userCouponId);
            if (existing == null) {
                throw new BusinessException(404, "领券记录不存在");
            }
            if (!existing.getUserId().equals(trimmedUserId)) {
                throw new BusinessException("无权操作他人的优惠券");
            }
            if (UserCouponStatus.USED.name().equals(existing.getStatus())) {
                throw new BusinessException("这张券已经使用过了");
            }
            String now = TimeUtils.nowStr();
            if (now.compareTo(existing.getStartTime()) < 0 || now.compareTo(existing.getEndTime()) > 0) {
                throw new BusinessException("该优惠券尚未生效或已过期");
            }
            int updated = userCouponMapper.markAsUsed(userCouponId, trimmedUserId, now);
            if (updated == 0) {
                throw new BusinessException("核销失败，优惠券状态已变更");
            }
        });
        UserCouponVO updatedVo = userCouponMapper.findVoById(userCouponId);
        enrichUserCouponScopeNames(List.of(updatedVo));
        return updatedVo;
    }

    private void enrichUserCouponScopeNames(List<UserCouponVO> records) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> couponIds = records.stream().map(UserCouponVO::getCouponId).distinct().toList();
        Map<Long, List<Long>> storeMapping = loadMappingList(couponMapper.findAllCouponStoreMappings(couponIds));
        Map<Long, List<Long>> productMapping = loadMappingList(couponMapper.findAllCouponProductMappings(couponIds));

        List<Long> allStoreIds = storeMapping.values().stream()
                .flatMap(List::stream)
                .distinct()
                .toList();
        List<Long> allProductIds = productMapping.values().stream()
                .flatMap(List::stream)
                .distinct()
                .toList();

        Map<Long, String> storeNameMap = allStoreIds.isEmpty()
                ? Collections.emptyMap()
                : storeMapper.findByIds(allStoreIds).stream()
                        .collect(Collectors.toMap(Store::getId, Store::getName));
        Map<Long, String> productNameMap = allProductIds.isEmpty()
                ? Collections.emptyMap()
                : productMapper.findByIds(allProductIds).stream()
                        .collect(Collectors.toMap(Product::getId, Product::getName));

        for (UserCouponVO vo : records) {
            if (ScopeType.ALL.name().equals(vo.getStoreScope())) {
                vo.setApplicableStoreNames(List.of("全部营业门店"));
            } else {
                List<String> names = storeMapping.getOrDefault(vo.getCouponId(), List.of()).stream()
                        .map(storeNameMap::get)
                        .filter(Objects::nonNull)
                        .toList();
                vo.setApplicableStoreNames(names);
            }
            if (ScopeType.ALL.name().equals(vo.getProductScope())) {
                vo.setApplicableProductNames(List.of("全场在售商品"));
            } else {
                List<String> names = productMapping.getOrDefault(vo.getCouponId(), List.of()).stream()
                        .map(productNameMap::get)
                        .filter(Objects::nonNull)
                        .toList();
                vo.setApplicableProductNames(names);
            }
        }
    }

    private Map<Long, Set<Long>> loadMappingSet(List<CouponMapper.MappingRow> rows) {
        Map<Long, Set<Long>> map = new HashMap<>();
        for (CouponMapper.MappingRow row : rows) {
            map.computeIfAbsent(row.getCouponId(), k -> new HashSet<>()).add(row.getTargetId());
        }
        return map;
    }

    private Map<Long, List<Long>> loadMappingList(List<CouponMapper.MappingRow> rows) {
        Map<Long, List<Long>> map = new HashMap<>();
        for (CouponMapper.MappingRow row : rows) {
            map.computeIfAbsent(row.getCouponId(), k -> new ArrayList<>()).add(row.getTargetId());
        }
        return map;
    }

    private StoreWithDistanceVO toStoreDistanceVo(Store store, double distanceMeters, boolean inRange) {
        StoreWithDistanceVO vo = new StoreWithDistanceVO();
        vo.setId(store.getId());
        vo.setName(store.getName());
        vo.setAddress(store.getAddress());
        vo.setCity(store.getCity());
        vo.setLat(store.getLat());
        vo.setLng(store.getLng());
        vo.setStatus(store.getStatus());
        vo.setDistanceMeters(distanceMeters);
        vo.setInRange(inRange);
        return vo;
    }

    private void validateCoordinates(double lat, double lng, double radiusKm) {
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            throw new BusinessException("经纬度坐标超出有效范围");
        }
        if (radiusKm <= 0.0 || radiusKm > 50.0) {
            throw new BusinessException("查询半径必须在 0 到 50 KM 之间");
        }
    }

    private String formatRadius(double radiusKm) {
        return radiusKm == Math.floor(radiusKm) ? String.valueOf((int) radiusKm) : String.valueOf(radiusKm);
    }
}
