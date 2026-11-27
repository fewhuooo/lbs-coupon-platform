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
import com.lbs.coupon.model.vo.CouponAdminVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        String normalizedStatus = (status == null || status.isBlank()) ? null : normalizeStatus(status);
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
        ValidatedCouponInput input = validateAndNormalize(req, true, null);
        String now = TimeUtils.nowStr();

        Coupon coupon = new Coupon();
        applyFields(coupon, input);
        coupon.setCreatedAt(now);
        coupon.setUpdatedAt(now);
        couponMapper.insert(coupon);

        if ("SELECTED".equals(coupon.getStoreScope()) && !input.storeIds().isEmpty()) {
            couponMapper.insertCouponStores(coupon.getId(), input.storeIds());
        }
        if ("SELECTED".equals(coupon.getProductScope()) && !input.productIds().isEmpty()) {
            couponMapper.insertCouponProducts(coupon.getId(), input.productIds());
        }
        return getById(coupon.getId());
    }

    @Transactional
    public CouponAdminVO update(Long id, CouponSaveRequest req) {
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
        }
        ValidatedCouponInput input = validateAndNormalize(req, false, existing);
        applyFields(existing, input);
        existing.setUpdatedAt(TimeUtils.nowStr());
        couponMapper.update(existing);

        couponMapper.deleteCouponStores(id);
        if ("SELECTED".equals(existing.getStoreScope()) && !input.storeIds().isEmpty()) {
            couponMapper.insertCouponStores(id, input.storeIds());
        }

        couponMapper.deleteCouponProducts(id);
        if ("SELECTED".equals(existing.getProductScope()) && !input.productIds().isEmpty()) {
            couponMapper.insertCouponProducts(id, input.productIds());
        }
        return getById(id);
    }

    public CouponAdminVO updateStatus(Long id, String status) {
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
        }
        String normalized = normalizeStatus(status);
        couponMapper.updateStatus(id, normalized, TimeUtils.nowStr());
        return getById(id);
    }

    @Transactional
    public void delete(Long id) {
        Coupon existing = couponMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "优惠券不存在: " + id);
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

    private ValidatedCouponInput validateAndNormalize(CouponSaveRequest req, boolean isCreate, Coupon existing) {
        String couponType = req.getCouponType().trim().toUpperCase();
        if (!"FULL_REDUCTION".equals(couponType) && !"DISCOUNT".equals(couponType) && !"CASH".equals(couponType)) {
            throw new BusinessException("优惠券类型只能为 FULL_REDUCTION、DISCOUNT 或 CASH");
        }

        double threshold = req.getThresholdAmount() == null ? 0.0 : req.getThresholdAmount();
        double discountValue = req.getDiscountValue();
        if ("DISCOUNT".equals(couponType)) {
            if (discountValue <= 0.0 || discountValue >= 10.0) {
                throw new BusinessException("折扣券折扣率必须在 0 到 10 之间（如 8.5 表示85折）");
            }
        } else if ("FULL_REDUCTION".equals(couponType)) {
            if (threshold <= 0.0) {
                throw new BusinessException("满减券的使用门槛必须大于 0");
            }
            if (discountValue > threshold) {
                throw new BusinessException("满减金额不能大于使用门槛");
            }
        }

        String startTime = TimeUtils.normalize(req.getStartTime());
        String endTime = TimeUtils.normalize(req.getEndTime());
        if (!TimeUtils.isValidRange(startTime, endTime)) {
            throw new BusinessException("生效结束时间必须晚于开始时间");
        }

        int totalStock = req.getTotalStock();
        int remainingStock;
        if (req.getRemainingStock() != null) {
            remainingStock = req.getRemainingStock();
        } else if (isCreate) {
            remainingStock = totalStock;
        } else {
            remainingStock = Math.min(existing.getRemainingStock(), totalStock);
        }
        if (remainingStock < 0 || remainingStock > totalStock) {
            throw new BusinessException("剩余库存必须在 0 到总库存之间");
        }

        String status = (req.getStatus() == null || req.getStatus().isBlank())
                ? (existing != null ? existing.getStatus() : "ACTIVE")
                : normalizeStatus(req.getStatus());

        String storeScope = normalizeScope(req.getStoreScope(), "可用门店范围");
        List<Long> storeIds = deduplicateIds(req.getStoreIds());
        if ("SELECTED".equals(storeScope)) {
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

        String productScope = normalizeScope(req.getProductScope(), "可用商品范围");
        List<Long> productIds = deduplicateIds(req.getProductIds());
        if ("SELECTED".equals(productScope)) {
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
                couponType,
                threshold,
                discountValue,
                totalStock,
                remainingStock,
                req.getPerUserLimit(),
                startTime,
                endTime,
                status,
                storeScope,
                productScope,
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

    private String normalizeScope(String scope, String label) {
        String upper = scope.trim().toUpperCase();
        if (!"ALL".equals(upper) && !"SELECTED".equals(upper)) {
            throw new BusinessException(label + "只能为 ALL 或 SELECTED");
        }
        return upper;
    }

    private String normalizeStatus(String status) {
        String upper = status.trim().toUpperCase();
        if (!"ACTIVE".equals(upper) && !"INACTIVE".equals(upper)) {
            throw new BusinessException("优惠券状态只能为 ACTIVE 或 INACTIVE");
        }
        return upper;
    }

    private record ValidatedCouponInput(
            String title,
            String description,
            String couponType,
            double thresholdAmount,
            double discountValue,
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
