package com.tcmmall.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record GoodsQuery(@Positive Long categoryId, @Size(max = 100) String keyword,
                         @DecimalMin("0") BigDecimal minPrice, @DecimalMin("0") BigDecimal maxPrice,
                         @Pattern(regexp = "default|sales_desc|price_asc|price_desc") String sort,
                         @Min(1) @Max(1000000) Integer pageNum, @Min(1) @Max(1000) Integer pageSize) {
    public GoodsQuery {
        keyword = keyword == null ? null : keyword.strip();
        sort = sort == null || sort.isBlank() ? "default" : sort;
        pageNum = pageNum == null ? 1 : pageNum;
        pageSize = pageSize == null ? 10 : pageSize;
    }

    public int offset() {
        return (pageNum - 1) * pageSize;
    }
}
