package com.tcmmall.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Order {
    private Long id;
    private String orderNo;
    private Long userId;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private BigDecimal goodsAmount;
    private BigDecimal shippingFee;
    private BigDecimal totalAmount;
    private String remark;
    private Integer status;
    private String payMethod;
    private String trackingNo;
    private String refundReason;
    private Integer refundStatus;
    private String refundRemark;
    private LocalDateTime refundTime;
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private LocalDateTime receiveTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<OrderDetail> details;
}
