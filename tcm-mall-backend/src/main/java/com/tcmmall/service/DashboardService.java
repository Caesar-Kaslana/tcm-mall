package com.tcmmall.service;

import com.tcmmall.mapper.DashboardMapper;
import com.tcmmall.mapper.UserMapper;
import com.tcmmall.vo.Dashboard;
import com.tcmmall.vo.Dashboard.Trend;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final DashboardMapper dashboard;
    private final UserMapper users;

    @Transactional(readOnly = true)
    public Dashboard summary() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(6);
        LocalDate end = today.plusDays(1);
        var totals = dashboard.totals(today.atStartOfDay(), end.atStartOfDay());
        var daily = dashboard.trend(start.atStartOfDay(), end.atStartOfDay())
                .stream().collect(Collectors.toMap(Trend::date, Function.identity()));
        var trend = start.datesUntil(end)
                .map(day -> daily.getOrDefault(day, new Trend(day, BigDecimal.ZERO.setScale(2), 0)))
                .toList();
        return new Dashboard(users.count(), totals.todayOrders(), totals.allOrders(), totals.revenue(),
                totals.todayRevenue(), totals.goods(), totals.lowStock(), totals.pendingShip(), totals.pendingRefund(),
                trend, dashboard.categorySales(), dashboard.topGoods(), dashboard.recentOrders(), dashboard.lowStockGoods());
    }
}
