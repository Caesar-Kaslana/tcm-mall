package com.tcmmall.mapper;

import com.tcmmall.entity.Order;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OrderMapper {
    int insert(Order order);
    int updateState(@Param("order") Order order, @Param("previous") int previous);
    Order selectById(Long id);
    Order lockById(Long id);
    Order lockByOrderNo(String orderNo);
    List<Order> selectByUserId(@Param("userId") Long userId, @Param("status") Integer status);
    List<Order> selectList(@Param("orderNo") String orderNo, @Param("status") Integer status,
                           @Param("offset") int offset, @Param("limit") int limit);
    long selectCount(@Param("orderNo") String orderNo, @Param("status") Integer status);
    List<Order> exportBatch(@Param("orderNo") String orderNo, @Param("status") Integer status,
                            @Param("beforeId") Long beforeId);
}
