package com.lbs.coupon.controller;

import com.lbs.coupon.common.ApiResponse;
import com.lbs.coupon.model.dto.StatusUpdateRequest;
import com.lbs.coupon.model.dto.StoreSaveRequest;
import com.lbs.coupon.model.entity.Store;
import com.lbs.coupon.service.StoreService;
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
@RequestMapping("/api/admin/stores")
@RequiredArgsConstructor
public class AdminStoreController {

    private final StoreService storeService;

    @GetMapping
    public ApiResponse<List<Store>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(storeService.list(keyword, status));
    }

    @PostMapping
    public ApiResponse<Store> create(@Valid @RequestBody StoreSaveRequest request) {
        return ApiResponse.success("门店创建成功", storeService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Store> update(
            @PathVariable Long id,
            @Valid @RequestBody StoreSaveRequest request) {
        return ApiResponse.success("门店更新成功", storeService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Store> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request) {
        return ApiResponse.success("门店状态已更新",
                storeService.updateStatus(id, request.getStatus(), request.getVersion()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        storeService.delete(id);
        return ApiResponse.success("门店删除成功", null);
    }
}
