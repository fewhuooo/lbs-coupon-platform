package com.lbs.coupon.model.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ClaimCouponRequest {

    @NotBlank(message = "用户ID不能为空")
    private String userId;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90.0", message = "纬度范围无效")
    @DecimalMax(value = "90.0", message = "纬度范围无效")
    private Double lat;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180.0", message = "经度范围无效")
    @DecimalMax(value = "180.0", message = "经度范围无效")
    private Double lng;

    @DecimalMin(value = "0.1", message = "查询半径必须大于 0")
    @DecimalMax(value = "50.0", message = "查询半径不能超过 50KM")
    private Double radiusKm = 5.0;

    private String idempotencyKey;
}
