package com.tcmmall.mapper;

import com.tcmmall.entity.Review;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ReviewMapper {
    int insert(Review review);
    Review selectById(Long id);
    List<Review> selectByUserId(Long userId);
    List<Review> selectPage(@Param("goodsId") Long goodsId, @Param("keyword") String keyword,
                            @Param("offset") int offset, @Param("limit") int limit);
    long count(@Param("goodsId") Long goodsId, @Param("keyword") String keyword);
    int reply(@Param("id") Long id, @Param("reply") String reply);
    int hide(Long id);
}
