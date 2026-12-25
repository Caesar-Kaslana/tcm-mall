package com.tcmmall.entity;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Address {
    private Long id;
    private Long userId;
    @Size(max = 50)
    private String receiverName;
    @Size(max = 20)
    private String receiverPhone;
    @Size(max = 50)
    private String province;
    @Size(max = 50)
    private String city;
    @Size(max = 50)
    private String district;
    @Size(max = 255)
    private String detailAddress;
    @Min(0) @Max(1)
    private Integer isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
