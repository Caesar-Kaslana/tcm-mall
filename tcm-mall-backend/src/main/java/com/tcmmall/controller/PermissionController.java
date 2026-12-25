package com.tcmmall.controller;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.entity.Permission;
import com.tcmmall.mapper.PermissionMapper;
import com.tcmmall.service.PermissionService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/permission")
@RequirePermission("permission:manage")
@RequiredArgsConstructor
public class PermissionController {
    private final PermissionMapper permissions;
    private final PermissionService service;

    @GetMapping("/list")
    public Result<List<Permission>> list(@RequestParam(required = false) Integer type) {
        return Result.success(permissions.selectList(type));
    }

    @GetMapping("/role/{roleId}")
    public Result<List<Permission>> byRole(@PathVariable Long roleId) {
        return Result.success(permissions.selectByRoleId(roleId));
    }

    @PostMapping("/add")
    public Result<Permission> add(@Valid @RequestBody Permission permission) {
        return Result.success(service.add(permission));
    }

    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody Permission permission) {
        service.update(permission);
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.success();
    }
}
