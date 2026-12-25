package com.tcmmall.service;

import com.tcmmall.dto.AccountRequests.AssignPermissionRequest;
import com.tcmmall.entity.Permission;
import com.tcmmall.entity.Role;
import com.tcmmall.mapper.PermissionMapper;
import com.tcmmall.mapper.RoleMapper;
import com.tcmmall.mapper.RolePermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleMapper roles;
    private final PermissionMapper permissions;
    private final RolePermissionMapper grants;
    private final UserService accounts;

    @Transactional
    public void update(Role role, boolean superAdmin) {
        require(role.getId() != null, 400, "缺少角色ID");
        Role current = found(roles.selectForUpdate(role.getId()), "角色");
        require(superAdmin || (!current.grantsSuperAdmin() && !role.grantsSuperAdmin()),
                403, "禁止修改超级管理员角色");
        require(role.getId() != 4L || !role.grantsSuperAdmin(), 400, "默认注册角色不能设为超级管理员");
        require(roles.update(role) == 1, 404, "角色不存在");
    }

    @Transactional
    public void delete(Long id, boolean superAdmin) {
        require(id != 1 && id != 4, 400, "不能删除系统管理员或默认注册角色");
        Role role = found(roles.selectForUpdate(id), "角色");
        require(superAdmin || !role.grantsSuperAdmin(), 403, "禁止删除超级管理员角色");
        require(roles.deleteById(id) == 1, 404, "角色不存在");
    }

    @Transactional
    public void assignPermissions(Long actorId, AssignPermissionRequest request) {
        Long roleId = request.roleId();
        Role role = found(roles.selectForUpdate(roleId), "角色");
        List<Long> ids = request.permissionIds().stream().distinct().toList();
        List<Role> active = roles.selectByUserId(actorId);
        if (active.stream().noneMatch(Role::grantsSuperAdmin)) {
            require(!role.grantsSuperAdmin(), 403, "禁止修改超级管理员权限");
            require(roles.selectAssignedByUserId(actorId).stream().noneMatch(r -> roleId.equals(r.getId())),
                    403, "禁止修改自身所属角色的权限");
            var allowed = accounts.grants(active).stream().map(Permission::getId).collect(Collectors.toSet());
            require(allowed.containsAll(ids), 403, "权限超出可授权范围");
        }
        require(roleId != 4L || ids.isEmpty(), 400, "默认注册角色不能授予后台权限");
        for (Long id : ids) found(permissions.selectById(id), "权限");
        grants.deleteByRoleId(roleId);
        if (!ids.isEmpty()) grants.batchInsert(roleId, ids);
    }
}
