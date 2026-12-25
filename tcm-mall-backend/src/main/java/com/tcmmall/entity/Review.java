package com.tcmmall.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Review {
    private Long id;
    private Long orderId;
    private Long userId;
    private String username;
    private String nickname;
    private Long goodsId;
    private String goodsName;
    private Integer rating;
    private String content;
    private String reply;
    private Integer status;
    private LocalDateTime createTime;
}
