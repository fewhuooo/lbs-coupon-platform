package com.lbs.coupon.model.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserCoupon {
    private Long id;
    private String userId;
    private Long couponId;
    private Integer claimSeq;
    private String idempotencyKey;
    private String couponTitle;
    private String couponType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountValue;
    private String startTime;
    private String endTime;
    private Long matchedStoreId;
    private String matchedStoreName;
    private Double matchedDistanceM;
    private String status;
    private String claimedAt;
    private String usedAt;
}
