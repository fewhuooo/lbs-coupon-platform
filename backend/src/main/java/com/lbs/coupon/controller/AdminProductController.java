package com.lbs.coupon.controller;

import com.lbs.coupon.common.ApiResponse;
import com.lbs.coupon.model.dto.ProductSaveRequest;
import com.lbs.coupon.model.dto.StatusUpdateRequest;
import com.lbs.coupon.model.entity.Product;
import com.lbs.coupon.service.ProductService;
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
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    public ApiResponse<List<Product>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(productService.list(keyword, status));
    }

    @PostMapping
    public ApiResponse<Product> create(@Valid @RequestBody ProductSaveRequest request) {
        return ApiResponse.success("商品创建成功", productService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Product> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductSaveRequest request) {
        return ApiResponse.success("商品更新成功", productService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Product> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request) {
        return ApiResponse.success("商品状态已更新",
                productService.updateStatus(id, request.getStatus(), request.getVersion()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.success("商品删除成功", null);
    }
}
