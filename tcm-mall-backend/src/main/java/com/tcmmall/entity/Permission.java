package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Permission {
    private Long id;
    @NotBlank @Size(max = 50)
    private String name;
    @NotBlank @Size(max = 50)
    private String code;
    @Size(max = 100)
    private String url;
    @Min(1) @Max(2)
    private Integer type;
    @PositiveOrZero
    private Long parentId;
    private Integer sort;
    @Size(max = 50)
    private String icon;
    @Min(0) @Max(1)
    private Integer status;
    private LocalDateTime createTime;
}
