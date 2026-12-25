package com.tcmmall.controller;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.dto.AccountRequests.AssignRoleRequest;
import com.tcmmall.dto.AccountRequests.Status;
import com.tcmmall.entity.Role;
import com.tcmmall.entity.User;
import com.tcmmall.mapper.RoleMapper;
import com.tcmmall.mapper.UserMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.UserService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/user")
@RequirePermission("user:manage")
@RequiredArgsConstructor
public class AdminUserController {
    private final UserMapper users;
    private final UserService accounts;
    private final RoleMapper roles;
    private final AuthContext auth;

    @GetMapping("/list")
    public Result<List<User>> list(@RequestParam(required = false) String keyword) {
        return Result.success(users.selectList(keyword));
    }

    @GetMapping("/{id}/roles")
    public Result<List<Role>> roles(@PathVariable Long id) {
        return Result.success(roles.selectAssignedByUserId(id));
    }

    @PostMapping("/assignRole")
    public Result<Void> assign(@Valid @RequestBody AssignRoleRequest request) {
        accounts.assignRoles(auth.userId(), request);
        return Result.success();
    }

    @PutMapping("/status/{id}")
    public Result<Void> status(@PathVariable Long id, @RequestParam(required = false) Integer status,
                               @Valid @RequestBody(required = false) Status body) {
        accounts.changeStatus(auth.userId(), id, body == null ? status : body.status());
        return Result.success();
    }
}
