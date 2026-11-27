package com.lbs.coupon.model.vo;

import com.lbs.coupon.model.entity.Product;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class NearbyCouponVO {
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
    private StoreWithDistanceVO nearestStore;
    private Double nearestDistanceMeters;
    private Integer matchedStoreCount;
    private Integer totalBoundStoreCount;
    private List<StoreWithDistanceVO> matchedStores;
    private List<Product> applicableProducts;
    private Integer userClaimedCount;
    private Boolean claimable;
    private String unclaimableReason;
}
