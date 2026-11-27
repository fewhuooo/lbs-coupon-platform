package com.lbs.coupon.model.enums;

import com.lbs.coupon.common.BusinessException;

public enum CouponType {
    FULL_REDUCTION,
    DISCOUNT,
    CASH;

    public static CouponType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("优惠券类型不能为空");
        }
        try {
            return CouponType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("优惠券类型只能为 FULL_REDUCTION、DISCOUNT 或 CASH");
        }
    }
}
