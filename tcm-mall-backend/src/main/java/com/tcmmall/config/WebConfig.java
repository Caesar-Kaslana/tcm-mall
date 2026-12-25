package com.tcmmall.config;

import com.tcmmall.interceptor.AiRateLimitInterceptor;
import com.tcmmall.interceptor.AuthInterceptor;
import com.tcmmall.interceptor.PermissionInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.servlet.config.annotation.*;

import java.nio.file.Path;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor auth;
    private final PermissionInterceptor permissions;
    private final AiRateLimitInterceptor aiLimit;

    @Value("${tcm.cors.allowed-origins}")
    private String[] origins;
    @Value("${tcm.upload-dir}")
    private Path uploadDir;

    @Bean
    static BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auth).addPathPatterns("/api/**");
        registry.addInterceptor(permissions).addPathPatterns("/api/admin/**");
        registry.addInterceptor(aiLimit).addPathPatterns("/api/ai/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization", "Accept", "Cache-Control")
                .exposedHeaders("Content-Disposition", "Retry-After")
                .allowCredentials(true).maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String base = uploadDir.toAbsolutePath().normalize().toUri().toASCIIString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(base.endsWith("/") ? base : base + "/");
    }
}
