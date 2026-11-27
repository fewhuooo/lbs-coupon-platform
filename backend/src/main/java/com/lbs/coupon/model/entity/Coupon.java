package com.lbs.coupon.model.entity;

import lombok.Data;

@Data
public class Coupon {
    private Long id;
    private String title;
    private String description;
    private String couponType;
    private Double thresholdAmount;
    private Double discountValue;
    private Integer totalStock;
    private Integer remainingStock;
    private Integer perUserLimit;
    private String startTime;
    private String endTime;
    private String status;
    private String storeScope;
    private String productScope;
    private String createdAt;
    private String updatedAt;
}
