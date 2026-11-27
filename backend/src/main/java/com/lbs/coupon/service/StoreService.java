package com.lbs.coupon.service;

import com.lbs.coupon.common.BusinessException;
import com.lbs.coupon.common.TimeUtils;
import com.lbs.coupon.geo.StoreGeoChangedEvent;
import com.lbs.coupon.mapper.CouponMapper;
import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.model.dto.StoreSaveRequest;
import com.lbs.coupon.model.entity.Store;
import com.lbs.coupon.model.enums.EntityStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreMapper storeMapper;
    private final CouponMapper couponMapper;
    private final ApplicationEventPublisher eventPublisher;

    public List<Store> list(String keyword, String status) {
        String normalizedStatus = (status == null || status.isBlank())
                ? null
                : EntityStatus.fromString(status, "门店状态").name();
        return storeMapper.findAll(keyword, normalizedStatus);
    }

    public Store getById(Long id) {
        Store store = storeMapper.findById(id);
        if (store == null) {
            throw new BusinessException(404, "门店不存在: " + id);
        }
        return store;
    }

    @Transactional
    public Store create(StoreSaveRequest req) {
        String now = TimeUtils.nowStr();
        Store store = new Store();
        store.setName(req.getName().trim());
        store.setAddress(req.getAddress().trim());
        store.setCity((req.getCity() == null || req.getCity().isBlank()) ? "广州市" : req.getCity().trim());
        store.setLat(req.getLat());
        store.setLng(req.getLng());
        store.setStatus(resolveStatus(req.getStatus(), EntityStatus.ACTIVE.name()));
        store.setCreatedAt(now);
        store.setUpdatedAt(now);
        storeMapper.insert(store);
        eventPublisher.publishEvent(new StoreGeoChangedEvent(store.getId(), false));
        return store;
    }

    @Transactional
    public Store update(Long id, StoreSaveRequest req) {
        Store existing = getById(id);
        existing.setName(req.getName().trim());
        existing.setAddress(req.getAddress().trim());
        existing.setCity((req.getCity() == null || req.getCity().isBlank()) ? existing.getCity() : req.getCity().trim());
        existing.setLat(req.getLat());
        existing.setLng(req.getLng());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            existing.setStatus(EntityStatus.fromString(req.getStatus(), "门店状态").name());
        }
        existing.setUpdatedAt(TimeUtils.nowStr());
        storeMapper.update(existing);
        eventPublisher.publishEvent(new StoreGeoChangedEvent(id, false));
        return existing;
    }

    @Transactional
    public Store updateStatus(Long id, String status) {
        Store existing = getById(id);
        String normalized = EntityStatus.fromString(status, "门店状态").name();
        String now = TimeUtils.nowStr();
        storeMapper.updateStatus(id, normalized, now);
        existing.setStatus(normalized);
        existing.setUpdatedAt(now);
        eventPublisher.publishEvent(new StoreGeoChangedEvent(id, false));
        return existing;
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        if (couponMapper.countCouponsByStoreId(id) > 0) {
            throw new BusinessException("该门店仍被优惠券关联，请先在优惠券中解除关联或设为停业");
        }
        storeMapper.deleteById(id);
        eventPublisher.publishEvent(new StoreGeoChangedEvent(id, true));
    }

    private String resolveStatus(String raw, String defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        return EntityStatus.fromString(raw, "门店状态").name();
    }
}
