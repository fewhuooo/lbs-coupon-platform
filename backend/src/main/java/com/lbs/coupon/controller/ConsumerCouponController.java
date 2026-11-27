package com.lbs.coupon.controller;

import com.lbs.coupon.common.ApiResponse;
import com.lbs.coupon.model.dto.ClaimCouponRequest;
import com.lbs.coupon.model.vo.NearbyQueryResultVO;
import com.lbs.coupon.model.vo.UserCouponVO;
import com.lbs.coupon.service.ConsumerLbsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/consumer")
@RequiredArgsConstructor
public class ConsumerCouponController {

    private final ConsumerLbsService consumerLbsService;

    @GetMapping("/coupons/nearby")
    public ApiResponse<NearbyQueryResultVO> queryNearbyCoupons(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5.0") double radiusKm,
            @RequestParam(defaultValue = "user_001") String userId) {
        return ApiResponse.success(consumerLbsService.queryNearbyCoupons(lat, lng, radiusKm, userId));
    }

    @PostMapping("/coupons/{couponId}/claim")
    public ApiResponse<UserCouponVO> claimCoupon(
            @PathVariable Long couponId,
            @Valid @RequestBody ClaimCouponRequest request) {
        return ApiResponse.success("领券成功", consumerLbsService.claimCoupon(couponId, request));
    }

    @GetMapping("/my-coupons")
    public ApiResponse<List<UserCouponVO>> getMyCoupons(
            @RequestParam(defaultValue = "user_001") String userId) {
        return ApiResponse.success(consumerLbsService.getMyCoupons(userId));
    }

    @PostMapping("/my-coupons/{id}/use")
    public ApiResponse<UserCouponVO> useCoupon(
            @PathVariable Long id,
            @RequestParam(defaultValue = "user_001") String userId) {
        return ApiResponse.success("核销成功", consumerLbsService.useCoupon(id, userId));
    }
}
