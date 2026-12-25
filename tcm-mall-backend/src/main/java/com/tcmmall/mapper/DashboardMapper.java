package com.tcmmall.mapper;

import com.tcmmall.vo.Dashboard.*;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface DashboardMapper {
    Totals totals(@Param("today") LocalDateTime today, @Param("tomorrow") LocalDateTime tomorrow);
    List<Trend> trend(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    List<CategorySale> categorySales();
    List<TopGoods> topGoods();
    List<RecentOrder> recentOrders();
    List<com.tcmmall.entity.Goods> lowStockGoods();
}
