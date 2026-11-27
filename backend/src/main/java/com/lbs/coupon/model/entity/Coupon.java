package com.lbs.coupon.model.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Coupon {
    private Long id;
    private String title;
    private String description;
    private String couponType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountValue;
    private Integer totalStock;
    private Integer remainingStock;
    private Integer perUserLimit;
    private String startTime;
    private String endTime;
    private String status;
    private String storeScope;
    private String productScope;
    private Integer version;
    private String createdAt;
    private String updatedAt;
}
