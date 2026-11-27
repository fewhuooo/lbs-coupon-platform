package com.lbs.coupon.controller;

import com.lbs.coupon.common.ApiResponse;
import com.lbs.coupon.mapper.CouponMapper;
import com.lbs.coupon.mapper.ProductMapper;
import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.mapper.UserCouponMapper;
import com.lbs.coupon.model.vo.DashboardStatsVO;
import com.lbs.coupon.model.vo.UserCouponVO;
import com.lbs.coupon.service.ConsumerLbsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final CouponMapper couponMapper;
    private final StoreMapper storeMapper;
    private final ProductMapper productMapper;
    private final UserCouponMapper userCouponMapper;
    private final ConsumerLbsService consumerLbsService;

    @GetMapping("/dashboard")
    public ApiResponse<DashboardStatsVO> dashboard() {
        DashboardStatsVO stats = new DashboardStatsVO();
        stats.setTotalCoupons(couponMapper.countAll());
        stats.setActiveCoupons(couponMapper.countActive());
        stats.setTotalStores(storeMapper.countAll());
        stats.setActiveStores(storeMapper.countActive());
        stats.setTotalProducts(productMapper.countAll());
        stats.setActiveProducts(productMapper.countActive());
        stats.setTotalClaimed(userCouponMapper.countTotal());
        stats.setTotalUsed(userCouponMapper.countUsed());
        return ApiResponse.success(stats);
    }

    @GetMapping("/claim-records")
    public ApiResponse<List<UserCouponVO>> claimRecords(
            @RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.success(consumerLbsService.getRecentClaimRecords(limit));
    }
}
