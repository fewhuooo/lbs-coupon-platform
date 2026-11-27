package com.lbs.coupon.mapper;

import com.lbs.coupon.model.entity.Store;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StoreMapper {

    List<Store> findAll(@Param("keyword") String keyword, @Param("status") String status);

    Store findById(@Param("id") Long id);

    List<Store> findByIds(@Param("ids") List<Long> ids);

    List<Store> findActiveInBoundingBox(
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLng") double minLng,
            @Param("maxLng") double maxLng);

    List<Store> findAllActive();

    int insert(Store store);

    int update(Store store);

    int updateWithOptimisticLock(Store store);

    int updateStatus(@Param("id") Long id, @Param("status") String status, @Param("updatedAt") String updatedAt);

    int updateStatusWithOptimisticLock(
            @Param("id") Long id,
            @Param("status") String status,
            @Param("version") Integer version,
            @Param("updatedAt") String updatedAt);

    int deleteById(@Param("id") Long id);

    int countAll();

    int countActive();
}
