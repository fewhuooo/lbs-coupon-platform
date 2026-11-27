package com.lbs.coupon.model.vo;

import lombok.Data;

import java.util.List;

@Data
public class UserCouponVO {
    private Long id;
    private String userId;
    private Long couponId;
    private String couponTitle;
    private String couponType;
    private Double thresholdAmount;
    private Double discountValue;
    private String startTime;
    private String endTime;
    private Long matchedStoreId;
    private String matchedStoreName;
    private Double matchedDistanceMeters;
    private String status;
    private String claimedAt;
    private String usedAt;
    private String storeScope;
    private String productScope;
    private List<String> applicableStoreNames;
    private List<String> applicableProductNames;
}
