package com.tcmmall.controller;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.entity.Purchase;
import com.tcmmall.service.PurchaseService;
import com.tcmmall.vo.PageResult;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequirePermission("purchase:manage")
@RequestMapping("/api/admin/purchase")
@RequiredArgsConstructor
public class PurchaseController {
    private final PurchaseService purchases;

    @GetMapping("/list")
    public Result<PageResult<Purchase>> list(@RequestParam(required = false) @Size(max = 100) String goodsName,
                                            @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int pageNum,
                                            @RequestParam(defaultValue = "10") @Min(1) @Max(1000) int pageSize) {
        return Result.success(purchases.page(goodsName, pageNum, pageSize));
    }

    @PostMapping("/add")
    public Result<Purchase> add(@Valid @RequestBody Purchase request) {
        return Result.success(purchases.add(request));
    }

    @GetMapping("/detail/{id}")
    public Result<Purchase> detail(@PathVariable Long id) {
        return Result.success(purchases.getById(id));
    }
}
