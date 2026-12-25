package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Notice {
    private Long id;
    @NotBlank @Size(max = 200)
    private String title;
    @Size(max = 15000)
    private String content;
    private Integer sort;
    @Min(0) @Max(1)
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
