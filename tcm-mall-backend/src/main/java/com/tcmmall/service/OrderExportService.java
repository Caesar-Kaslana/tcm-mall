package com.tcmmall.service;

import com.tcmmall.entity.Order;
import com.tcmmall.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderExportService {
    private static final List<String> STATES = List.of("待付款", "待发货", "待收货", "已完成", "已取消", "退款中", "已退款");
    private final OrderMapper orders;

    public void write(OutputStream output, String orderNo, Integer status) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8));
        writer.write('\uFEFF');
        row(writer, "订单号", "用户ID", "收货人", "联系电话", "收货地址", "商品金额", "运费",
                "订单总额", "状态", "支付方式", "物流单号", "创建时间", "备注", "退款原因", "审核备注");
        Long before = null;
        while (true) {
            List<Order> batch = orders.exportBatch(orderNo, status, before);
            if (batch.isEmpty()) break;
            for (Order order : batch) {
                row(writer, order.getOrderNo(), order.getUserId(), order.getReceiverName(), order.getReceiverPhone(),
                        order.getReceiverAddress(), order.getGoodsAmount(), order.getShippingFee(), order.getTotalAmount(),
                        STATES.get(order.getStatus()), order.getPayMethod(), order.getTrackingNo(), order.getCreateTime(),
                        order.getRemark(), order.getRefundReason(), order.getRefundRemark());
            }
            before = batch.get(batch.size() - 1).getId();
            writer.flush();
        }
        writer.flush();
    }

    private static void row(Writer writer, Object... values) throws IOException {
        writer.write(Arrays.stream(values).map(OrderExportService::cell).collect(Collectors.joining(",")));
        writer.write("\r\n");
    }

    private static String cell(Object value) {
        String text = Objects.toString(value, "");
        String trimmed = text.stripLeading();
        if (!trimmed.isEmpty() && "=+-@＝＋－＠".indexOf(trimmed.charAt(0)) >= 0) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
