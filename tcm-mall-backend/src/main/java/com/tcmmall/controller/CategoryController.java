package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.entity.Category;
import com.tcmmall.mapper.CategoryMapper;
import com.tcmmall.service.GoodsService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryMapper categories;
    private final GoodsService goods;

    @PublicApi
    @GetMapping({"/goods/category/list", "/category/list"})
    public Result<List<Category>> list(@RequestParam(required = false) Long parentId) {
        return Result.success(categories.selectList(parentId));
    }

    @RequirePermission("category:manage")
    @GetMapping({"/admin/category/all", "/admin/category/list"})
    public Result<List<Category>> all() {
        return Result.success(categories.selectAll());
    }

    @RequirePermission("category:manage")
    @PostMapping("/admin/category/add")
    public Result<Category> add(@Valid @RequestBody Category category) {
        return Result.success(goods.saveCategory(category, true));
    }

    @RequirePermission("category:manage")
    @PutMapping("/admin/category/update")
    public Result<Category> update(@Valid @RequestBody Category category) {
        return Result.success(goods.saveCategory(category, false));
    }

    @RequirePermission("category:manage")
    @DeleteMapping("/admin/category/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        goods.deleteCategory(id);
        return Result.success();
    }
}
