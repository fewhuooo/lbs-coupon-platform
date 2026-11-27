package com.lbs.coupon.controller;

import com.lbs.coupon.common.ApiResponse;
import com.lbs.coupon.model.dto.CouponSaveRequest;
import com.lbs.coupon.model.dto.StatusUpdateRequest;
import com.lbs.coupon.model.vo.CouponAdminVO;
import com.lbs.coupon.service.CouponAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/coupons")
@RequiredArgsConstructor
public class AdminCouponController {

    private final CouponAdminService couponAdminService;

    @GetMapping
    public ApiResponse<List<CouponAdminVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(couponAdminService.listAll(keyword, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<CouponAdminVO> getById(@PathVariable Long id) {
        return ApiResponse.success(couponAdminService.getById(id));
    }

    @PostMapping
    public ApiResponse<CouponAdminVO> create(@Valid @RequestBody CouponSaveRequest request) {
        return ApiResponse.success("创建成功", couponAdminService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CouponAdminVO> update(
            @PathVariable Long id,
            @Valid @RequestBody CouponSaveRequest request) {
        return ApiResponse.success("更新成功", couponAdminService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<CouponAdminVO> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request) {
        return ApiResponse.success("状态已更新",
                couponAdminService.updateStatus(id, request.getStatus(), request.getVersion()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        couponAdminService.delete(id);
        return ApiResponse.success("删除成功", null);
    }
}
