package com.lbs.coupon.mapper;

import com.lbs.coupon.model.entity.UserCoupon;
import com.lbs.coupon.model.vo.UserCouponVO;
import lombok.Data;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserCouponMapper {

    int insert(UserCoupon userCoupon);

    UserCouponVO findVoById(@Param("id") Long id);

    UserCouponVO findVoByIdempotencyKey(@Param("userId") String userId, @Param("idempotencyKey") String idempotencyKey);

    List<UserCouponVO> findByUserId(@Param("userId") String userId);

    List<UserCouponVO> findAllRecent(@Param("limit") int limit);

    int countByUserAndCoupon(@Param("userId") String userId, @Param("couponId") Long couponId);

    int countByCouponId(@Param("couponId") Long couponId);

    List<CouponCountRow> countByUserGroupedByCoupon(@Param("userId") String userId);

    List<CouponCountRow> countByCouponIds(@Param("couponIds") List<Long> couponIds);

    List<CouponCountRow> countAllGroupedByCoupon();

    int markAsUsed(@Param("id") Long id, @Param("userId") String userId, @Param("usedAt") String usedAt);

    int countTotal();

    int countUsed();

    @Data
    class CouponCountRow {
        private Long couponId;
        private Integer cnt;
    }
}
