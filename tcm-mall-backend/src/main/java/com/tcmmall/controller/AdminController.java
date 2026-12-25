package com.tcmmall.controller;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.service.DashboardService;
import com.tcmmall.vo.Dashboard;
import com.tcmmall.vo.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final DashboardService dashboard;

    @RequirePermission("dashboard:view")
    @GetMapping("/dashboard")
    public Result<Dashboard> dashboard() {
        return Result.success(dashboard.summary());
    }
}
