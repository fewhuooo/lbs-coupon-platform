package com.lbs.coupon.model.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StoreSaveRequest {

    @NotBlank(message = "门店名称不能为空")
    private String name;

    @NotBlank(message = "门店地址不能为空")
    private String address;

    private String city;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90.0", message = "纬度范围必须在 -90 到 90 之间")
    @DecimalMax(value = "90.0", message = "纬度范围必须在 -90 到 90 之间")
    private Double lat;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180.0", message = "经度范围必须在 -180 到 180 之间")
    @DecimalMax(value = "180.0", message = "经度范围必须在 -180 到 180 之间")
    private Double lng;

    private String status;

    private Integer version;
}
