package com.lbs.coupon.model.entity;

import lombok.Data;

@Data
public class Store {
    private Long id;
    private String name;
    private String address;
    private String city;
    private Double lat;
    private Double lng;
    private String status;
    private Integer version;
    private String createdAt;
    private String updatedAt;
}
