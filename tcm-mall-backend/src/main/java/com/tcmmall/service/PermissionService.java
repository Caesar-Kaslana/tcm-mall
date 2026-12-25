package com.tcmmall.service;

import com.tcmmall.entity.Permission;
import com.tcmmall.mapper.PermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;

import static com.tcmmall.exception.BusinessException.require;

@Service
@RequiredArgsConstructor
public class PermissionService {
    private final PermissionMapper permissions;

    @Transactional
    public Permission add(Permission permission) {
        validateParent(permission);
        permissions.insert(permission);
        return permissions.selectById(permission.getId());
    }

    @Transactional
    public void update(Permission permission) {
        require(permission.getId() != null, 400, "缺少权限ID");
        validateParent(permission);
        require(permissions.update(permission) == 1, 404, "权限不存在");
    }

    private void validateParent(Permission permission) {
        Long parent = permission.getParentId();
        if (parent == null || parent == 0) return;
        // Serialize tree changes so two simultaneous moves cannot create a cycle.
        var parents = new HashMap<Long, Long>();
        permissions.selectTreeForUpdate().forEach(p -> parents.put(p.getId(), p.getParentId()));
        var visited = new HashSet<Long>();
        visited.add(permission.getId());
        while (parent != null && parent > 0) {
            require(visited.add(parent), 400, "不能循环设置父权限");
            require(parents.containsKey(parent), 400, "父权限不存在");
            parent = parents.get(parent);
        }
    }

    @Transactional
    public void delete(Long id) {
        require(permissions.selectTreeForUpdate().stream().noneMatch(p -> id.equals(p.getParentId())),
                409, "请先移除子权限");
        require(permissions.deleteById(id) == 1, 404, "权限不存在");
    }
}
