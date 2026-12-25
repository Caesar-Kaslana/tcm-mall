package com.tcmmall.controller;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.dto.AccountRequests.AssignPermissionRequest;
import com.tcmmall.entity.Role;
import com.tcmmall.mapper.RoleMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.RoleService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.tcmmall.exception.BusinessException.*;

@RestController
@RequestMapping("/api/admin/role")
@RequirePermission("role:manage")
@RequiredArgsConstructor
public class RoleController {
    private final RoleMapper roles;
    private final RoleService service;
    private final AuthContext auth;

    @GetMapping("/list")
    public Result<List<Role>> list(@RequestParam(required = false) String keyword) {
        return Result.success(roles.selectList(keyword));
    }

    @PostMapping("/add")
    public Result<Role> add(@Valid @RequestBody Role role) {
        require(!role.grantsSuperAdmin() || auth.isSuperAdmin(), 403, "禁止创建超级管理员角色");
        roles.insert(role);
        return Result.success(roles.selectById(role.getId()));
    }

    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody Role role) {
        service.update(role, auth.isSuperAdmin());
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id, auth.isSuperAdmin());
        return Result.success();
    }

    @GetMapping("/detail/{id}")
    public Result<Role> detail(@PathVariable Long id) {
        return Result.success(found(roles.selectById(id), "角色"));
    }

    @PostMapping("/assignPermission")
    public Result<Void> assignPermission(@Valid @RequestBody AssignPermissionRequest request) {
        service.assignPermissions(auth.userId(), request);
        return Result.success();
    }
}
