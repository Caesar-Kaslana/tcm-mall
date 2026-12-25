package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Category {
    private Long id;
    @NotBlank @Size(max = 50)
    private String name;
    @PositiveOrZero
    private Long parentId;
    private Integer sort;
    @Size(max = 100)
    private String icon;
    @Min(0) @Max(1)
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
