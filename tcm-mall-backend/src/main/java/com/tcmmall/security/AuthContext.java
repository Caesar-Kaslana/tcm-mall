package com.tcmmall.security;

import com.tcmmall.entity.Permission;
import com.tcmmall.entity.Role;
import com.tcmmall.entity.User;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequestScope
public class AuthContext {
    private Long userId;
    private String username;
    private List<Role> roles;
    private Set<String> permissionCodes;

    public void authenticate(User user, List<Role> roles, List<Permission> permissions) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.roles = List.copyOf(roles);
        this.permissionCodes = permissions.stream().map(Permission::getCode).collect(Collectors.toUnmodifiableSet());
    }

    public Long userId() { return userId; }
    public String username() { return username; }
    public List<Role> roles() { return roles; }
    public boolean isSuperAdmin() { return roles.stream().anyMatch(Role::grantsSuperAdmin); }
    public Set<String> permissionCodes() { return permissionCodes; }

    public void clear() {
        userId = null;
        username = null;
        roles = null;
        permissionCodes = null;
    }
}
