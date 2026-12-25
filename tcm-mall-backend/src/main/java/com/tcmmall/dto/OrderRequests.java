package com.tcmmall.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.*;
import java.util.List;

public final class OrderRequests {
    private OrderRequests() {}

    public record AddCart(@NotNull @Positive Long goodsId, @NotNull @Positive Integer quantity) {}
    public record Quantity(@NotNull @Positive Integer quantity) {}
    public record Checkout(@NotNull @Positive Long addressId, @Size(max = 255) String remark,
                           @Size(min = 1, max = 200) List<@NotNull @Positive Long> cartIds) {}
    public record BuyNow(@NotNull @Positive Long goodsId, @NotNull @Positive Integer quantity,
                         @NotNull @Positive Long addressId, @Size(max = 255) String remark) {}

    public enum PayMethod { WECHAT, ALIPAY, BALANCE }
    public record Payment(@Size(max = 50) String orderNo, @JsonAlias("id") @Positive Long orderId,
                          PayMethod payMethod) {}
    public record Shipment(@Size(max = 64) String trackingNo) {}
    public record Refund(@NotBlank @Size(max = 255) String reason) {}
    public record Decision(@NotNull Boolean approve, @Size(max = 255) String remark) {}
}
