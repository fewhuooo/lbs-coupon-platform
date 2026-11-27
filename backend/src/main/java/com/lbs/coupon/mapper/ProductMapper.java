package com.lbs.coupon.mapper;

import com.lbs.coupon.model.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {

    List<Product> findAll(@Param("keyword") String keyword, @Param("status") String status);

    Product findById(@Param("id") Long id);

    Product findBySku(@Param("sku") String sku);

    List<Product> findByIds(@Param("ids") List<Long> ids);

    List<Product> findAllActive();

    int insert(Product product);

    int update(Product product);

    int updateWithOptimisticLock(Product product);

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
