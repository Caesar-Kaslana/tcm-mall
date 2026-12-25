package com.tcmmall.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.tcmmall.annotation.PublicApi;

import java.util.List;

@Configuration
@OpenAPIDefinition(info = @Info(title = "中医商城 API", version = "1.0"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
    @Bean
    OperationCustomizer publicOperations() {
        return (operation, handler) -> {
            if (handler.hasMethodAnnotation(PublicApi.class) || handler.getBeanType().isAnnotationPresent(PublicApi.class)) {
                operation.setSecurity(List.of());
            }
            return operation;
        };
    }
}
