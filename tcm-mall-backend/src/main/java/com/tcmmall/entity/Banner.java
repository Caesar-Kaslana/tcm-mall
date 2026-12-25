package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Banner {
    private Long id;
    @Size(max = 100)
    private String title;
    @NotBlank @Size(max = 255)
    private String image;
    @Size(max = 255)
    private String linkUrl;
    private Integer sort;
    @Min(0) @Max(1)
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
