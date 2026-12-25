package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Goods {
    private Long id;
    @Size(min = 1, max = 100)
    private String name;
    @Positive
    private Long categoryId;
    private String categoryName;
    @Size(max = 255)
    private String cover;
    @DecimalMin("0.00") @Digits(integer = 8, fraction = 2)
    private BigDecimal price;
    @PositiveOrZero
    private Integer stock;
    private Integer sales;
    @Size(max = 15000)
    private String description;
    @Size(max = 4000)
    private String effect;
    @Size(max = 4000)
    private String usage;
    @Size(max = 4000)
    private String contraindication;
    @Size(max = 60)
    private String origin;
    @Size(max = 100)
    private String nature;
    @Size(max = 60)
    private String spec;
    @Size(max = 200)
    private String tags;
    private BigDecimal rating;
    private Integer reviewCount;
    @Min(0) @Max(1)
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
