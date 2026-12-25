package com.tcmmall.vo;

import com.tcmmall.entity.Goods;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record Dashboard(long userCount, long todayOrderCount, long totalOrderCount,
                        BigDecimal totalRevenue, BigDecimal todayRevenue, long goodsCount,
                        long lowStockCount, long pendingShipCount, long pendingRefundCount,
                        List<Trend> salesTrend, List<CategorySale> categorySales, List<TopGoods> topGoods,
                        List<RecentOrder> recentOrders, List<Goods> lowStockGoods) {
    public record Totals(long todayOrders, long allOrders, BigDecimal revenue, BigDecimal todayRevenue,
                         long pendingShip, long pendingRefund, long goods, long lowStock) {}
    public record Trend(LocalDate date, BigDecimal amount, long orderCount) {}
    public record CategorySale(String name, BigDecimal value) {}
    public record TopGoods(Long id, String name, String cover, long sales, BigDecimal amount) {}
    public record RecentOrder(Long id, String orderNo, BigDecimal totalAmount, int status, LocalDateTime createTime) {}
}
