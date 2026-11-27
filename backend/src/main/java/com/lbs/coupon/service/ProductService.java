package com.lbs.coupon.service;

import com.lbs.coupon.common.BusinessException;
import com.lbs.coupon.common.TimeUtils;
import com.lbs.coupon.mapper.CouponMapper;
import com.lbs.coupon.mapper.ProductMapper;
import com.lbs.coupon.model.dto.ProductSaveRequest;
import com.lbs.coupon.model.entity.Product;
import com.lbs.coupon.model.enums.EntityStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final CouponMapper couponMapper;

    public List<Product> list(String keyword, String status) {
        String normalizedStatus = (status == null || status.isBlank())
                ? null
                : EntityStatus.fromString(status, "商品状态").name();
        return productMapper.findAll(keyword, normalizedStatus);
    }

    public Product getById(Long id) {
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在: " + id);
        }
        return product;
    }

    @Transactional
    public Product create(ProductSaveRequest req) {
        String sku = req.getSku().trim();
        if (productMapper.findBySku(sku) != null) {
            throw new BusinessException("商品 SKU 已存在: " + sku);
        }
        String now = TimeUtils.nowStr();
        Product product = new Product();
        product.setName(req.getName().trim());
        product.setSku(sku);
        product.setCategory(req.getCategory().trim());
        product.setPrice(req.getPrice());
        product.setStatus(resolveStatus(req.getStatus(), EntityStatus.ACTIVE.name()));
        product.setVersion(0);
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        productMapper.insert(product);
        return product;
    }

    @Transactional
    public Product update(Long id, ProductSaveRequest req) {
        if (req.getVersion() == null) {
            throw new BusinessException("更新商品必须携带版本号 version");
        }
        Product existing = getById(id);
        String sku = req.getSku().trim();
        Product sameSku = productMapper.findBySku(sku);
        if (sameSku != null && !sameSku.getId().equals(id)) {
            throw new BusinessException("商品 SKU 已被其他商品使用: " + sku);
        }
        existing.setName(req.getName().trim());
        existing.setSku(sku);
        existing.setCategory(req.getCategory().trim());
        existing.setPrice(req.getPrice());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            existing.setStatus(EntityStatus.fromString(req.getStatus(), "商品状态").name());
        }
        existing.setVersion(req.getVersion());
        existing.setUpdatedAt(TimeUtils.nowStr());
        int updated = productMapper.updateWithOptimisticLock(existing);
        if (updated == 0) {
            throw new BusinessException(409, "商品已被其他操作修改，请刷新后重试");
        }
        return productMapper.findById(id);
    }

    @Transactional
    public Product updateStatus(Long id, String status) {
        return updateStatus(id, status, null);
    }

    @Transactional
    public Product updateStatus(Long id, String status, Integer version) {
        getById(id);
        String normalized = EntityStatus.fromString(status, "商品状态").name();
        String now = TimeUtils.nowStr();
        if (version != null) {
            int updated = productMapper.updateStatusWithOptimisticLock(id, normalized, version, now);
            if (updated == 0) {
                throw new BusinessException(409, "商品已被其他操作修改，请刷新后重试");
            }
        } else {
            productMapper.updateStatus(id, normalized, now);
        }
        return productMapper.findById(id);
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        if (couponMapper.countCouponsByProductId(id) > 0) {
            throw new BusinessException("该商品仍被优惠券关联，请先在优惠券中解除关联或下架");
        }
        productMapper.deleteById(id);
    }

    private String resolveStatus(String raw, String defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        return EntityStatus.fromString(raw, "商品状态").name();
    }
}
