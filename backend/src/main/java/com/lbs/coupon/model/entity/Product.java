package com.lbs.coupon.model.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Product {
    private Long id;
    private String name;
    private String sku;
    private String category;
    private BigDecimal price;
    private String status;
    private String createdAt;
    private String updatedAt;
}
