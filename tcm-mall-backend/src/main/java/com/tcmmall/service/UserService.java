package com.tcmmall.service;

import com.tcmmall.dto.AccountRequests.*;
import com.tcmmall.entity.*;
import com.tcmmall.mapper.*;
import com.tcmmall.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper users;
    private final RoleMapper roles;
    private final PermissionMapper permissions;
    private final UserRoleMapper userRoles;
    private final BCryptPasswordEncoder encoder;
    private final JwtService jwt;

    public record LoginResult(String token, User user, List<Role> roles, List<Permission> permissions,
                              List<String> permissionCodes) {}

    public LoginResult login(Login request) {
        checkLength(request.password());
        User user = users.selectByUsername(request.username());
        require(user != null && encoder.matches(request.password(), user.getPassword()), 401, "用户名或密码错误");
        require(user.getStatus() == 1, 403, "账号已禁用");
        List<Role> active = roles.selectByUserId(user.getId());
        List<Permission> grants = grants(active);
        user.setPassword(null);
        return new LoginResult(jwt.issue(user), user, active, grants,
                grants.stream().map(Permission::getCode).toList());
    }

    public List<Permission> grants(List<Role> active) {
        if (active.isEmpty()) return List.of();
        return permissions.selectByRoleIds(active.stream().map(Role::getId).toList());
    }

    @Transactional
    public void register(Register request) {
        checkLength(request.password());
        require(users.selectByUsername(request.username()) == null, 409, "用户名已存在");
        User user = new User();
        user.setUsername(request.username());
        user.setPassword(encoder.encode(request.password()));
        user.setNickname(request.nickname() == null ? request.username() : request.nickname());
        user.setPhone(request.phone());
        user.setEmail(request.email());
        users.insert(user);
        userRoles.batchInsert(user.getId(), List.of(4L));
    }

    @Transactional
    public void changePassword(Long id, Password request) {
        checkLength(request.oldPassword());
        checkLength(request.newPassword());
        User current = found(users.selectForUpdate(id), "用户");
        require(encoder.matches(request.oldPassword(), current.getPassword()), 400, "原密码错误");
        users.updatePassword(id, encoder.encode(request.newPassword()));
    }

    private void checkLength(String password) {
        require(password.getBytes(StandardCharsets.UTF_8).length <= 72, 400, "密码不能超过72字节");
    }

    public void changeStatus(Long actorId, Long id, Integer status) {
        require(status != null && (status == 0 || status == 1), 400, "状态必须为0或1");
        require(status == 1 || !actorId.equals(id), 400, "禁止禁用自身");
        require(users.updateStatus(id, status) == 1, 404, "用户不存在");
    }

    @Transactional
    public void assignRoles(Long actorId, AssignRoleRequest request) {
        require(!actorId.equals(request.userId()), 400, "禁止修改自身角色");
        found(users.selectForUpdate(request.userId()), "用户");
        List<Long> ids = request.roleIds().stream().distinct().sorted().toList();
        List<Role> requested = ids.stream().map(id -> found(roles.selectForUpdate(id), "角色")).toList();
        List<Role> active = roles.selectByUserId(actorId);
        if (active.stream().noneMatch(Role::grantsSuperAdmin)) {
            require(roles.selectAssignedByUserId(request.userId()).stream().noneMatch(Role::grantsSuperAdmin),
                    403, "禁止修改超级管理员的角色");
            var allowed = grants(active).stream().map(Permission::getCode).collect(Collectors.toSet());
            for (Role role : requested) {
                require(!role.grantsSuperAdmin(), 403, "禁止分配超级管理员角色");
                require(permissions.selectByRoleId(role.getId()).stream()
                        .allMatch(p -> allowed.contains(p.getCode())), 403, "角色超出可授权范围");
            }
        }
        userRoles.deleteByUserId(request.userId());
        if (!ids.isEmpty()) userRoles.batchInsert(request.userId(), ids);
    }
}
