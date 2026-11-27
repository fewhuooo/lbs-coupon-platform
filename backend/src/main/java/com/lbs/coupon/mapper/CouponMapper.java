package com.lbs.coupon.mapper;

import com.lbs.coupon.model.entity.Coupon;
import lombok.Data;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CouponMapper {

    List<Coupon> findAll(@Param("keyword") String keyword, @Param("status") String status);

    Coupon findById(@Param("id") Long id);

    Coupon findByIdForUpdate(@Param("id") Long id);

    List<Coupon> findActiveValid(@Param("now") String now);

    int insert(Coupon coupon);

    int updateWithOptimisticLock(Coupon coupon);

    int updateStatus(@Param("id") Long id, @Param("status") String status, @Param("updatedAt") String updatedAt);

    int updateStatusWithOptimisticLock(
            @Param("id") Long id,
            @Param("status") String status,
            @Param("version") Integer version,
            @Param("updatedAt") String updatedAt);

    int deleteById(@Param("id") Long id);

    int decrementStockAtomically(@Param("id") Long id, @Param("version") Integer version, @Param("now") String now);

    void insertCouponStores(@Param("couponId") Long couponId, @Param("storeIds") List<Long> storeIds);

    void deleteCouponStores(@Param("couponId") Long couponId);

    List<Long> findStoreIdsByCouponId(@Param("couponId") Long couponId);

    List<MappingRow> findAllCouponStoreMappings(@Param("couponIds") List<Long> couponIds);

    int countCouponsByStoreId(@Param("storeId") Long storeId);

    void insertCouponProducts(@Param("couponId") Long couponId, @Param("productIds") List<Long> productIds);

    void deleteCouponProducts(@Param("couponId") Long couponId);

    List<Long> findProductIdsByCouponId(@Param("couponId") Long couponId);

    List<MappingRow> findAllCouponProductMappings(@Param("couponIds") List<Long> couponIds);

    int countCouponsByProductId(@Param("productId") Long productId);

    int countAll();

    int countActive();

    @Data
    class MappingRow {
        private Long couponId;
        private Long targetId;
    }
}
