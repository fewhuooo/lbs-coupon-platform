package com.lbs.coupon.model.enums;

import com.lbs.coupon.common.BusinessException;

public enum ScopeType {
    ALL,
    SELECTED;

    public static ScopeType fromString(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(label + "不能为空");
        }
        try {
            return ScopeType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(label + "只能为 ALL 或 SELECTED");
        }
    }
}
