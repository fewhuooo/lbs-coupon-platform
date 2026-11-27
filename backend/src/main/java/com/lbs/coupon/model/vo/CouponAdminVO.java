package com.lbs.coupon.model.vo;

import com.lbs.coupon.model.entity.Product;
import com.lbs.coupon.model.entity.Store;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CouponAdminVO {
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
    private List<Long> storeIds;
    private List<Store> stores;
    private List<Long> productIds;
    private List<Product> products;
    private Integer claimedCount;
}
