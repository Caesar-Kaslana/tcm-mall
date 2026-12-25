package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.dto.GoodsQuery;
import com.tcmmall.entity.Goods;
import com.tcmmall.mapper.GoodsMapper;
import com.tcmmall.service.GoodsService;
import com.tcmmall.vo.PageResult;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import static com.tcmmall.exception.BusinessException.require;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GoodsController {
    private final GoodsService service;
    private final GoodsMapper goods;

    @PublicApi
    @GetMapping("/goods/list")
    public Result<PageResult<Goods>> list(@Valid @ParameterObject @ModelAttribute GoodsQuery query) {
        return Result.success(service.page(query, 1));
    }

    @PublicApi
    @GetMapping("/goods/detail/{id}")
    public Result<Goods> detail(@PathVariable Long id) {
        return Result.success(service.detail(id));
    }

    @RequirePermission("goods:manage")
    @GetMapping("/admin/goods/list")
    public Result<PageResult<Goods>> adminList(@Valid @ParameterObject @ModelAttribute GoodsQuery query,
                                              @RequestParam(required = false) @Min(0) @Max(1) Integer status) {
        return Result.success(service.page(query, status));
    }

    @RequirePermission("goods:manage")
    @PostMapping("/admin/goods/add")
    public Result<Goods> add(@Valid @RequestBody Goods item) {
        return Result.success(service.save(item, true));
    }

    @RequirePermission("goods:manage")
    @PutMapping("/admin/goods/update")
    public Result<Goods> update(@Valid @RequestBody Goods item) {
        return Result.success(service.save(item, false));
    }

    @RequirePermission("goods:manage")
    @DeleteMapping("/admin/goods/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        require(goods.deleteById(id) == 1, 404, "商品不存在");
        return Result.success();
    }

    @RequirePermission("goods:manage")
    @PutMapping("/admin/goods/status/{id}")
    public Result<Void> status(@PathVariable Long id, @RequestParam @Min(0) @Max(1) int status) {
        require(goods.updateStatus(id, status) == 1, 404, "商品不存在");
        return Result.success();
    }

    @RequirePermission("goods:manage")
    @GetMapping({"/admin/goods/lowStock", "/admin/goods/low-stock"})
    public Result<List<Goods>> lowStock(@RequestParam(defaultValue = "10") @Min(1) int threshold) {
        return Result.success(goods.selectLowStock(threshold));
    }
}
