package com.tcmmall.mapper;

import com.tcmmall.entity.Favorite;
import com.tcmmall.entity.Goods;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface FavoriteMapper {
    List<Goods> list(Long userId);
    Favorite find(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
    int insert(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
    int delete(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
}
