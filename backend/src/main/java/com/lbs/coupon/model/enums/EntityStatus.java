package com.lbs.coupon.model.enums;

import com.lbs.coupon.common.BusinessException;

public enum EntityStatus {
    ACTIVE,
    INACTIVE;

    public static EntityStatus fromString(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(label + "不能为空");
        }
        try {
            return EntityStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(label + "只能为 ACTIVE 或 INACTIVE");
        }
    }
}
