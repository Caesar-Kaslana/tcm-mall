package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.entity.Banner;
import com.tcmmall.mapper.BannerMapper;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.tcmmall.exception.BusinessException.require;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BannerController {
    private final BannerMapper mapper;

    @PublicApi
    @GetMapping("/banner/list")
    public Result<List<Banner>> list() {
        return Result.success(mapper.selectList(1));
    }

    @RequirePermission("banner:manage")
    @GetMapping("/admin/banner/list")
    public Result<List<Banner>> adminList() {
        return Result.success(mapper.selectList(null));
    }

    @RequirePermission("banner:manage")
    @PostMapping("/admin/banner/add")
    public Result<Banner> add(@Valid @RequestBody Banner body) {
        mapper.insert(body);
        return Result.success(mapper.selectById(body.getId()));
    }

    @RequirePermission("banner:manage")
    @PutMapping("/admin/banner/update")
    public Result<Void> update(@Valid @RequestBody Banner body) {
        require(body.getId() != null, 400, "缺少记录ID");
        require(mapper.update(body) == 1, 404, "记录不存在");
        return Result.success();
    }

    @RequirePermission("banner:manage")
    @DeleteMapping("/admin/banner/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        require(mapper.deleteById(id) == 1, 404, "记录不存在");
        return Result.success();
    }
}
