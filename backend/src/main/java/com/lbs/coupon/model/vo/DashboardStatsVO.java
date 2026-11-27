package com.lbs.coupon.model.vo;

import lombok.Data;

@Data
public class DashboardStatsVO {
    private Integer totalCoupons;
    private Integer activeCoupons;
    private Integer totalStores;
    private Integer activeStores;
    private Integer totalProducts;
    private Integer activeProducts;
    private Integer totalClaimed;
    private Integer totalUsed;
}
