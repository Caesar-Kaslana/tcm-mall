package com.tcmmall.interceptor;

import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.security.AuthContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import static com.tcmmall.exception.BusinessException.require;

@Component
@RequiredArgsConstructor
public class PermissionInterceptor implements HandlerInterceptor {
    private final AuthContext auth;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) return true;
        require(auth.userId() != null, 401, "请先登录");
        RequirePermission grant = method.getMethodAnnotation(RequirePermission.class);
        if (grant == null) {
            grant = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequirePermission.class);
        }
        // Unannotated admin methods are closed by default, including for the built-in administrator.
        require(grant != null && (auth.isSuperAdmin() ||
                (auth.permissionCodes().contains("admin") && auth.permissionCodes().contains(grant.value()))),
                403, "无权限访问");
        return true;
    }
}
