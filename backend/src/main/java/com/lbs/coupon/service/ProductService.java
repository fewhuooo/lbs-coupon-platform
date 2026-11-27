package com.lbs.coupon.service;

import com.lbs.coupon.common.BusinessException;
import com.lbs.coupon.common.TimeUtils;
import com.lbs.coupon.mapper.ProductMapper;
import com.lbs.coupon.model.dto.ProductSaveRequest;
import com.lbs.coupon.model.entity.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;

    public List<Product> list(String keyword, String status) {
        String normalizedStatus = (status == null || status.isBlank()) ? null : normalizeStatus(status);
        return productMapper.findAll(keyword, normalizedStatus);
    }

    public Product getById(Long id) {
        Product product = productMapper.findById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在: " + id);
        }
        return product;
    }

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
        product.setStatus(normalizeStatus(req.getStatus(), "ACTIVE"));
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        productMapper.insert(product);
        return product;
    }

    public Product update(Long id, ProductSaveRequest req) {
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
            existing.setStatus(normalizeStatus(req.getStatus()));
        }
        existing.setUpdatedAt(TimeUtils.nowStr());
        productMapper.update(existing);
        return existing;
    }

    public Product updateStatus(Long id, String status) {
        Product existing = getById(id);
        String normalized = normalizeStatus(status);
        String now = TimeUtils.nowStr();
        productMapper.updateStatus(id, normalized, now);
        existing.setStatus(normalized);
        existing.setUpdatedAt(now);
        return existing;
    }

    public void delete(Long id) {
        getById(id);
        productMapper.deleteById(id);
    }

    private String normalizeStatus(String status, String defaultValue) {
        if (status == null || status.isBlank()) {
            return defaultValue;
        }
        return normalizeStatus(status);
    }

    private String normalizeStatus(String status) {
        String upper = status.trim().toUpperCase();
        if (!"ACTIVE".equals(upper) && !"INACTIVE".equals(upper)) {
            throw new BusinessException("商品状态只能为 ACTIVE 或 INACTIVE");
        }
        return upper;
    }
}
