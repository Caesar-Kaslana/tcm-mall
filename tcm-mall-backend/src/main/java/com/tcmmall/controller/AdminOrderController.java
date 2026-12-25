package com.tcmmall.controller;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.dto.OrderRequests.Decision;
import com.tcmmall.dto.OrderRequests.Shipment;
import com.tcmmall.entity.Order;
import com.tcmmall.service.DashboardService;
import com.tcmmall.service.OrderExportService;
import com.tcmmall.service.OrderService;
import com.tcmmall.vo.Dashboard;
import com.tcmmall.vo.PageResult;
import com.tcmmall.vo.Result;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/admin/order")
@RequirePermission("order:manage")
@RequiredArgsConstructor
public class AdminOrderController {
    private final OrderService orders;
    private final DashboardService dashboard;
    private final OrderExportService exportService;

    @GetMapping("/list")
    public Result<PageResult<Order>> list(@RequestParam(required = false) @Size(max = 50) String orderNo,
                                         @RequestParam(required = false) @Min(0) @Max(6) Integer status,
                                         @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int pageNum,
                                         @RequestParam(defaultValue = "10") @Min(1) @Max(1000) int pageSize) {
        return Result.success(orders.page(orderNo, status, pageNum, pageSize));
    }

    @GetMapping("/detail/{id}")
    public Result<Order> detail(@PathVariable Long id) {
        return Result.success(orders.adminDetail(id));
    }

    @PutMapping("/ship/{id}")
    public Result<Order> ship(@PathVariable Long id, @Valid @RequestBody(required = false) Shipment shipment) {
        return Result.success(orders.ship(id, shipment == null ? null : shipment.trackingNo()));
    }

    @PutMapping("/refund/{id}")
    public Result<Order> refund(@PathVariable Long id, @Valid @RequestBody Decision request) {
        return Result.success(orders.decideRefund(id, request));
    }

    @GetMapping("/statistics")
    @RequirePermission("dashboard:view")
    public Result<Dashboard> statistics() {
        return Result.success(dashboard.summary());
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public void export(@RequestParam(required = false) @Size(max = 50) String orderNo,
                       @RequestParam(required = false) @Min(0) @Max(6) Integer status,
                       HttpServletResponse response) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"orders.csv\"");
        response.setHeader("Cache-Control", "no-store");
        exportService.write(response.getOutputStream(), orderNo, status);
    }
}
