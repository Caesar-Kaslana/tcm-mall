package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Role {
    public boolean grantsSuperAdmin() {
        return "admin".equals(code) || "ROLE_ADMIN".equals(code);
    }

    private Long id;
    @NotBlank @Size(max = 50)
    private String name;
    @NotBlank @Size(max = 50)
    private String code;
    @Size(max = 255)
    private String description;
    @Min(0) @Max(1)
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
