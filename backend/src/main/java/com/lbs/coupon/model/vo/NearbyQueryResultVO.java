package com.lbs.coupon.model.vo;

import lombok.Data;

import java.util.List;

@Data
public class NearbyQueryResultVO {
    private Double userLat;
    private Double userLng;
    private Double radiusKm;
    private List<StoreWithDistanceVO> allStores;
    private List<StoreWithDistanceVO> nearbyStores;
    private List<NearbyCouponVO> coupons;
}
