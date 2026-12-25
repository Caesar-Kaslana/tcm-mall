package com.tcmmall.mapper;

import com.tcmmall.entity.Cart;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CartMapper {
    int insert(Cart cart);
    int updateQuantity(@Param("id") Long id, @Param("userId") Long userId, @Param("quantity") int quantity);
    int deleteOwned(@Param("id") Long id, @Param("userId") Long userId);
    Cart selectById(Long id);
    Cart selectByUserIdAndGoodsId(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
    List<Cart> selectByUserId(Long userId);
    List<Cart> lockSelection(@Param("userId") Long userId, @Param("ids") List<Long> ids);
    int deleteBatch(@Param("userId") Long userId, @Param("ids") List<Long> ids);
}
