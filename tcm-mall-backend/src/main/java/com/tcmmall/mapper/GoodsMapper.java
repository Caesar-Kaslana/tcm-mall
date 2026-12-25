package com.tcmmall.mapper;

import com.tcmmall.dto.GoodsQuery;
import com.tcmmall.entity.Goods;
import org.apache.ibatis.annotations.Param;
import java.util.Collection;
import java.util.List;

public interface GoodsMapper {
    int insert(Goods goods);
    int update(Goods goods);
    int deleteById(Long id);
    Goods selectById(Long id);
    Goods selectForUpdate(Long id);
    List<Goods> selectPage(@Param("q") GoodsQuery query, @Param("categories") Collection<Long> categories,
                           @Param("status") Integer status);
    long selectCount(@Param("q") GoodsQuery query, @Param("categories") Collection<Long> categories,
                     @Param("status") Integer status);
    int updateStatus(@Param("id") Long id, @Param("status") int status);
    int renameCategory(@Param("categoryId") Long categoryId, @Param("categoryName") String categoryName);
    int deductStock(@Param("id") Long id, @Param("qty") int qty);
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
    int increaseStock(@Param("id") Long id, @Param("qty") int qty);
    int refreshRating(Long id);
    List<Goods> selectLowStock(int threshold);
    List<Goods> searchInStock(@Param("terms") Collection<String> terms);
}
