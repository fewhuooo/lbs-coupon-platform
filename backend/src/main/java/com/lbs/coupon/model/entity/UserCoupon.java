package com.lbs.coupon.model.entity;

import lombok.Data;

@Data
public class UserCoupon {
    private Long id;
    private String userId;
    private Long couponId;
    private Long matchedStoreId;
    private String matchedStoreName;
    private Double matchedDistanceM;
    private String status;
    private String claimedAt;
    private String usedAt;
}
