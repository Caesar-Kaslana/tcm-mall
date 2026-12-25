package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.entity.Notice;
import com.tcmmall.mapper.NoticeMapper;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.tcmmall.exception.BusinessException.require;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NoticeController {
    private final NoticeMapper mapper;

    @PublicApi
    @GetMapping("/notice/list")
    public Result<List<Notice>> list() {
        return Result.success(mapper.selectList(1));
    }

    @RequirePermission("notice:manage")
    @GetMapping("/admin/notice/list")
    public Result<List<Notice>> adminList() {
        return Result.success(mapper.selectList(null));
    }

    @RequirePermission("notice:manage")
    @PostMapping("/admin/notice/add")
    public Result<Notice> add(@Valid @RequestBody Notice body) {
        mapper.insert(body);
        return Result.success(mapper.selectById(body.getId()));
    }

    @RequirePermission("notice:manage")
    @PutMapping("/admin/notice/update")
    public Result<Void> update(@Valid @RequestBody Notice body) {
        require(body.getId() != null, 400, "缺少记录ID");
        require(mapper.update(body) == 1, 404, "记录不存在");
        return Result.success();
    }

    @RequirePermission("notice:manage")
    @DeleteMapping("/admin/notice/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        require(mapper.deleteById(id) == 1, 404, "记录不存在");
        return Result.success();
    }
}
