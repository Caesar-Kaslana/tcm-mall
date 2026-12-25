package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Purchase {
    private Long id;
    private String purchaseNo;
    @NotNull @Positive
    private Long goodsId;
    private String goodsName;
    @NotNull @Positive
    private Integer quantity;
    @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2)
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    @Size(max = 100)
    private String supplier;
    @Size(max = 255)
    private String remark;
    private LocalDateTime createTime;
}
