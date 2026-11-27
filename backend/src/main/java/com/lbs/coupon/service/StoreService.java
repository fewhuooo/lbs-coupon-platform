package com.lbs.coupon.service;

import com.lbs.coupon.common.BusinessException;
import com.lbs.coupon.common.TimeUtils;
import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.model.dto.StoreSaveRequest;
import com.lbs.coupon.model.entity.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreMapper storeMapper;

    public List<Store> list(String keyword, String status) {
        String normalizedStatus = (status == null || status.isBlank()) ? null : normalizeStatus(status);
        return storeMapper.findAll(keyword, normalizedStatus);
    }

    public Store getById(Long id) {
        Store store = storeMapper.findById(id);
        if (store == null) {
            throw new BusinessException(404, "门店不存在: " + id);
        }
        return store;
    }

    public Store create(StoreSaveRequest req) {
        String now = TimeUtils.nowStr();
        Store store = new Store();
        store.setName(req.getName().trim());
        store.setAddress(req.getAddress().trim());
        store.setCity((req.getCity() == null || req.getCity().isBlank()) ? "广州市" : req.getCity().trim());
        store.setLat(req.getLat());
        store.setLng(req.getLng());
        store.setStatus(normalizeStatus(req.getStatus(), "ACTIVE"));
        store.setCreatedAt(now);
        store.setUpdatedAt(now);
        storeMapper.insert(store);
        return store;
    }

    public Store update(Long id, StoreSaveRequest req) {
        Store existing = getById(id);
        existing.setName(req.getName().trim());
        existing.setAddress(req.getAddress().trim());
        existing.setCity((req.getCity() == null || req.getCity().isBlank()) ? existing.getCity() : req.getCity().trim());
        existing.setLat(req.getLat());
        existing.setLng(req.getLng());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            existing.setStatus(normalizeStatus(req.getStatus()));
        }
        existing.setUpdatedAt(TimeUtils.nowStr());
        storeMapper.update(existing);
        return existing;
    }

    public Store updateStatus(Long id, String status) {
        Store existing = getById(id);
        String normalized = normalizeStatus(status);
        String now = TimeUtils.nowStr();
        storeMapper.updateStatus(id, normalized, now);
        existing.setStatus(normalized);
        existing.setUpdatedAt(now);
        return existing;
    }

    public void delete(Long id) {
        getById(id);
        storeMapper.deleteById(id);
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
            throw new BusinessException("门店状态只能为 ACTIVE 或 INACTIVE");
        }
        return upper;
    }
}
