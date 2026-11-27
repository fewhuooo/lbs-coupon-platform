package com.lbs.coupon.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CouponSaveRequest {

    @NotBlank(message = "优惠券名称不能为空")
    private String title;

    private String description;

    @NotBlank(message = "优惠券类型不能为空")
    private String couponType;

    @NotNull(message = "使用门槛不能为空")
    @DecimalMin(value = "0.00", message = "门槛金额不能为负")
    private BigDecimal thresholdAmount;

    @NotNull(message = "优惠额度不能为空")
    @DecimalMin(value = "0.01", message = "优惠额度必须大于 0")
    private BigDecimal discountValue;

    @NotNull(message = "总库存不能为空")
    @Min(value = 1, message = "总库存至少为 1")
    private Integer totalStock;

    @Min(value = 0, message = "剩余库存不能为负")
    private Integer remainingStock;

    @NotNull(message = "每人限领次数不能为空")
    @Min(value = 1, message = "每人限领至少为 1")
    private Integer perUserLimit;

    @NotBlank(message = "生效开始时间不能为空")
    private String startTime;

    @NotBlank(message = "生效结束时间不能为空")
    private String endTime;

    private String status;

    @NotBlank(message = "可用门店范围不能为空")
    private String storeScope;

    @NotBlank(message = "可用商品范围不能为空")
    private String productScope;

    private List<Long> storeIds;

    private List<Long> productIds;

    private Integer version;
}
