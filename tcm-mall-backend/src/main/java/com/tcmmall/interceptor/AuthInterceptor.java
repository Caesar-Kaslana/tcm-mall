package com.tcmmall.interceptor;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.entity.Role;
import com.tcmmall.entity.User;
import com.tcmmall.mapper.RoleMapper;
import com.tcmmall.mapper.UserMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.security.JwtService;
import com.tcmmall.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

import static com.tcmmall.exception.BusinessException.require;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtService jwt;
    private final UserMapper users;
    private final RoleMapper roles;
    private final UserService accounts;
    private final AuthContext auth;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method) || method.hasMethodAnnotation(PublicApi.class)
                || method.getBeanType().isAnnotationPresent(PublicApi.class)) {
            return true;
        }
        JwtService.Identity identity = jwt.parse(request.getHeader("Authorization"));
        User user = users.selectById(identity.userId());
        require(user != null && user.getStatus() == 1 && user.getTokenVersion() == identity.version(),
                401, "登录已失效，请重新登录");
        List<Role> active = roles.selectByUserId(user.getId());
        auth.authenticate(user, active, accounts.grants(active));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        auth.clear();
    }
}
