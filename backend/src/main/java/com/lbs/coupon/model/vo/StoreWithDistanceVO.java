package com.lbs.coupon.model.vo;

import lombok.Data;

@Data
public class StoreWithDistanceVO {
    private Long id;
    private String name;
    private String address;
    private String city;
    private Double lat;
    private Double lng;
    private String status;
    private Double distanceMeters;
    private Boolean inRange;
}
