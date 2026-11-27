package com.lbs.coupon.service;

import com.lbs.coupon.common.BusinessException;
import com.lbs.coupon.common.TimeUtils;
import com.lbs.coupon.mapper.CouponMapper;
import com.lbs.coupon.mapper.ProductMapper;
import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.mapper.UserCouponMapper;
import com.lbs.coupon.model.dto.CouponSaveRequest;
import com.lbs.coupon.model.entity.Coupon;
import com.lbs.coupon.model.entity.Product;
import com.lbs.coupon.model.entity.Store;
import com.lbs.coupon.model.enums.CouponType;
import com.lbs.coupon.model.enums.EntityStatus;
import com.lbs.coupon.model.enums.ScopeType;
import com.lbs.coupon.model.vo.CouponAdminVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CouponAdminService {

    private final CouponMapper couponMapper;
    private final StoreMapper storeMapper;
    private final ProductMapper productMapper;
    private final UserCouponMapper userCouponMapper;

    public List<CouponAdminVO> listAll(String keyword, String status) {
        String normalizedStatus = (status == null || status.isBlank())
                ? null
                : EntityStatus.fromString(status, "优惠券状态").name();
        List<Coupon> coupons = couponMapper.findAll(keyword, normalizedStatus);
        if (coupons.isEmpty()) {
            return List.of();
        }
        return enrichCoupons(coupons);
    }

    public CouponAdminVO getById(Long id) {
        Coupon coupon = couponMapper.findById(id);
        if (coupon == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
        }
        return enrichCoupons(List.of(coupon)).get(0);
    }

    @Transactional
    public CouponAdminVO create(CouponSaveRequest req) {
        ValidatedCouponInput input = validateAndNormalize(req, true, null, 0);
        String now = TimeUtils.nowStr();

        Coupon coupon = new Coupon();
        applyFields(coupon, input);
        coupon.setVersion(0);
        coupon.setCreatedAt(now);
        coupon.setUpdatedAt(now);
        couponMapper.insert(coupon);

        if (ScopeType.SELECTED.name().equals(coupon.getStoreScope()) && !input.storeIds().isEmpty()) {
            couponMapper.insertCouponStores(coupon.getId(), input.storeIds());
        }
        if (ScopeType.SELECTED.name().equals(coupon.getProductScope()) && !input.productIds().isEmpty()) {
            couponMapper.insertCouponProducts(coupon.getId(), input.productIds());
        }
        return getById(coupon.getId());
    }

    @Transactional
    public CouponAdminVO update(Long id, CouponSaveRequest req) {
        if (req.getVersion() == null) {
            throw new BusinessException("更新优惠券必须携带版本号 version");
        }
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
        }
        int claimedCount = userCouponMapper.countByCouponId(id);
        ValidatedCouponInput input = validateAndNormalize(req, false, existing, claimedCount);

        int expectedVersion = req.getVersion();
        applyFields(existing, input);
        existing.setVersion(expectedVersion);
        existing.setUpdatedAt(TimeUtils.nowStr());

        int updated = couponMapper.updateWithOptimisticLock(existing);
        if (updated == 0) {
            throw new BusinessException(409, "优惠券已被其他操作修改，请刷新后重试");
        }

        couponMapper.deleteCouponStores(id);
        if (ScopeType.SELECTED.name().equals(existing.getStoreScope()) && !input.storeIds().isEmpty()) {
            couponMapper.insertCouponStores(id, input.storeIds());
        }

        couponMapper.deleteCouponProducts(id);
        if (ScopeType.SELECTED.name().equals(existing.getProductScope()) && !input.productIds().isEmpty()) {
            couponMapper.insertCouponProducts(id, input.productIds());
        }
        return getById(id);
    }

    @Transactional
    public CouponAdminVO updateStatus(Long id, String status) {
        return updateStatus(id, status, null);
    }

    @Transactional
    public CouponAdminVO updateStatus(Long id, String status, Integer version) {
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
        }
        String normalized = EntityStatus.fromString(status, "优惠券状态").name();
        String now = TimeUtils.nowStr();
        if (version != null) {
            int updated = couponMapper.updateStatusWithOptimisticLock(id, normalized, version, now);
            if (updated == 0) {
                throw new BusinessException(409, "优惠券已被其他操作修改，请刷新后重试");
            }
        } else {
            couponMapper.updateStatus(id, normalized, now);
        }
        return getById(id);
    }

    @Transactional
    public void delete(Long id) {
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
        }
        if (userCouponMapper.countByCouponId(id) > 0) {
            throw new BusinessException("该优惠券已有用户领取记录，禁止删除，请改为下架");
        }
        couponMapper.deleteById(id);
    }

    private void applyFields(Coupon coupon, ValidatedCouponInput input) {
        coupon.setTitle(input.title());
        coupon.setDescription(input.description());
        coupon.setCouponType(input.couponType());
        coupon.setThresholdAmount(input.thresholdAmount());
        coupon.setDiscountValue(input.discountValue());
        coupon.setTotalStock(input.totalStock());
        coupon.setRemainingStock(input.remainingStock());
        coupon.setPerUserLimit(input.perUserLimit());
        coupon.setStartTime(input.startTime());
        coupon.setEndTime(input.endTime());
        coupon.setStatus(input.status());
        coupon.setStoreScope(input.storeScope());
        coupon.setProductScope(input.productScope());
    }

    private ValidatedCouponInput validateAndNormalize(
            CouponSaveRequest req, boolean isCreate, Coupon existing, int claimedCount) {
        CouponType couponType = CouponType.fromString(req.getCouponType());

        BigDecimal threshold = req.getThresholdAmount() == null ? BigDecimal.ZERO : req.getThresholdAmount();
        BigDecimal discountValue = req.getDiscountValue();
        if (couponType == CouponType.DISCOUNT) {
            if (discountValue.compareTo(BigDecimal.ZERO) <= 0 || discountValue.compareTo(BigDecimal.TEN) >= 0) {
                throw new BusinessException("折扣券折扣率必须在 0 到 10 之间（如 8.5 表示85折）");
            }
        } else if (couponType == CouponType.FULL_REDUCTION) {
            if (threshold.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("满减券的使用门槛必须大于 0");
            }
            if (discountValue.compareTo(threshold) > 0) {
                throw new BusinessException("满减金额不能大于使用门槛");
            }
        }

        String startTime = TimeUtils.normalize(req.getStartTime());
        String endTime = TimeUtils.normalize(req.getEndTime());
        if (!TimeUtils.isValidRange(startTime, endTime)) {
            throw new BusinessException("生效结束时间必须晚于开始时间");
        }

        int totalStock = req.getTotalStock();
        if (!isCreate && totalStock < claimedCount) {
            throw new BusinessException("总库存不能小于已领取数量（" + claimedCount + "）");
        }
        int maxRemaining = totalStock - claimedCount;

        int remainingStock;
        if (req.getRemainingStock() != null) {
            remainingStock = req.getRemainingStock();
        } else if (isCreate) {
            remainingStock = totalStock;
        } else {
            remainingStock = Math.min(existing.getRemainingStock(), maxRemaining);
        }
        if (remainingStock < 0 || remainingStock > maxRemaining) {
            throw new BusinessException("剩余库存必须在 0 到 " + maxRemaining + " 之间（已领取 " + claimedCount + " 张）");
        }

        String status = (req.getStatus() == null || req.getStatus().isBlank())
                ? (existing != null ? existing.getStatus() : EntityStatus.ACTIVE.name())
                : EntityStatus.fromString(req.getStatus(), "优惠券状态").name();

        ScopeType storeScope = ScopeType.fromString(req.getStoreScope(), "可用门店范围");
        List<Long> storeIds = deduplicateIds(req.getStoreIds());
        if (storeScope == ScopeType.SELECTED) {
            if (storeIds.isEmpty()) {
                throw new BusinessException("选择指定门店时，至少需关联 1 家门店");
            }
            List<Store> foundStores = storeMapper.findByIds(storeIds);
            if (foundStores.size() != storeIds.size()) {
                throw new BusinessException("部分关联门店不存在，请刷新后重试");
            }
        } else {
            storeIds = List.of();
        }

        ScopeType productScope = ScopeType.fromString(req.getProductScope(), "可用商品范围");
        List<Long> productIds = deduplicateIds(req.getProductIds());
        if (productScope == ScopeType.SELECTED) {
            if (productIds.isEmpty()) {
                throw new BusinessException("选择指定商品时，至少需关联 1 件商品");
            }
            List<Product> foundProducts = productMapper.findByIds(productIds);
            if (foundProducts.size() != productIds.size()) {
                throw new BusinessException("部分关联商品不存在，请刷新后重试");
            }
        } else {
            productIds = List.of();
        }

        return new ValidatedCouponInput(
                req.getTitle().trim(),
                req.getDescription() == null ? "" : req.getDescription().trim(),
                couponType.name(),
                threshold,
                discountValue,
                totalStock,
                remainingStock,
                req.getPerUserLimit(),
                startTime,
                endTime,
                status,
                storeScope.name(),
                productScope.name(),
                storeIds,
                productIds
        );
    }

    private List<CouponAdminVO> enrichCoupons(List<Coupon> coupons) {
        List<Long> couponIds = coupons.stream().map(Coupon::getId).toList();

        Map<Long, List<Long>> storeIdMap = new HashMap<>();
        for (CouponMapper.MappingRow row : couponMapper.findAllCouponStoreMappings(couponIds)) {
            storeIdMap.computeIfAbsent(row.getCouponId(), k -> new ArrayList<>()).add(row.getTargetId());
        }

        Map<Long, List<Long>> productIdMap = new HashMap<>();
        for (CouponMapper.MappingRow row : couponMapper.findAllCouponProductMappings(couponIds)) {
            productIdMap.computeIfAbsent(row.getCouponId(), k -> new ArrayList<>()).add(row.getTargetId());
        }

        Map<Long, Store> storeById = storeMapper.findAll(null, null).stream()
                .collect(Collectors.toMap(Store::getId, Function.identity()));
        Map<Long, Product> productById = productMapper.findAll(null, null).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Map<Long, Integer> claimedMap = userCouponMapper.countAllGroupedByCoupon().stream()
                .collect(Collectors.toMap(UserCouponMapper.CouponCountRow::getCouponId, UserCouponMapper.CouponCountRow::getCnt));

        return coupons.stream().map(c -> {
            CouponAdminVO vo = new CouponAdminVO();
            vo.setId(c.getId());
            vo.setTitle(c.getTitle());
            vo.setDescription(c.getDescription());
            vo.setCouponType(c.getCouponType());
            vo.setThresholdAmount(c.getThresholdAmount());
            vo.setDiscountValue(c.getDiscountValue());
            vo.setTotalStock(c.getTotalStock());
            vo.setRemainingStock(c.getRemainingStock());
            vo.setPerUserLimit(c.getPerUserLimit());
            vo.setStartTime(c.getStartTime());
            vo.setEndTime(c.getEndTime());
            vo.setStatus(c.getStatus());
            vo.setStoreScope(c.getStoreScope());
            vo.setProductScope(c.getProductScope());
            vo.setVersion(c.getVersion());
            vo.setCreatedAt(c.getCreatedAt());
            vo.setUpdatedAt(c.getUpdatedAt());

            List<Long> sIds = storeIdMap.getOrDefault(c.getId(), Collections.emptyList());
            vo.setStoreIds(sIds);
            vo.setStores(sIds.stream().map(storeById::get).filter(s -> s != null).toList());

            List<Long> pIds = productIdMap.getOrDefault(c.getId(), Collections.emptyList());
            vo.setProductIds(pIds);
            vo.setProducts(pIds.stream().map(productById::get).filter(p -> p != null).toList());

            vo.setClaimedCount(claimedMap.getOrDefault(c.getId(), 0));
            return vo;
        }).toList();
    }

    private List<Long> deduplicateIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(ids));
    }

    private record ValidatedCouponInput(
            String title,
            String description,
            String couponType,
            BigDecimal thresholdAmount,
            BigDecimal discountValue,
            int totalStock,
            int remainingStock,
            int perUserLimit,
            String startTime,
            String endTime,
            String status,
            String storeScope,
            String productScope,
            List<Long> storeIds,
            List<Long> productIds
    ) {
    }
}
