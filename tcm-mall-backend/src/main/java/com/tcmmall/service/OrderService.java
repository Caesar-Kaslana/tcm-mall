package com.tcmmall.service;

import com.tcmmall.dto.OrderRequests.*;
import com.tcmmall.entity.*;
import com.tcmmall.mapper.*;
import com.tcmmall.util.BusinessNumbers;
import com.tcmmall.vo.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class OrderService {
    private static final int UNPAID = 0, PAID = 1, SHIPPED = 2, COMPLETED = 3,
            CANCELLED = 4, REFUNDING = 5, REFUNDED = 6;
    public static final BigDecimal FREE_SHIPPING = new BigDecimal("199.00");
    public static final BigDecimal SHIPPING_FEE = new BigDecimal("12.00");
    private final OrderMapper orders;
    private final OrderDetailMapper details;
    private final CartMapper carts;
    private final GoodsMapper goods;
    private final AddressService addresses;
    private final UserMapper users;

    private record Item(Long goodsId, int quantity) {}

    @Transactional
    public Order checkout(Long userId, Checkout request) {
        users.lockById(userId);
        Address address = addresses.owned(userId, request.addressId());
        List<Long> ids = request.cartIds();
        require(ids == null || new HashSet<>(ids).size() == ids.size(), 400, "购物车记录不能重复");
        List<Cart> rows = carts.lockSelection(userId, ids);
        require(ids == null || rows.size() == ids.size(), 403, "购物车记录不存在或无权限访问");
        require(!rows.isEmpty(), 400, "购物车为空");
        require(rows.size() <= 200, 400, "每单最多结算200种商品");
        List<Item> items = rows.stream().map(c -> new Item(c.getGoodsId(), c.getQuantity())).toList();
        Order order = create(userId, address, request.remark(), items);
        require(carts.deleteBatch(userId, rows.stream().map(Cart::getId).toList()) == rows.size(),
                409, "购物车已发生变化");
        return order;
    }

    @Transactional
    public Order buyNow(Long userId, BuyNow request) {
        users.lockById(userId);
        Address address = addresses.owned(userId, request.addressId());
        return create(userId, address, request.remark(), List.of(new Item(request.goodsId(), request.quantity())));
    }

    private Order create(Long userId, Address address, String remark, List<Item> items) {
        // Cart rows and restoration rows are ordered by goods_id to lock stock in the same order.
        List<OrderDetail> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Item item : items) {
            require(item.quantity() > 0, 400, "商品数量必须为正数");
            require(goods.deductStock(item.goodsId(), item.quantity()) == 1, 409, "商品库存不足或已下架");
            // A locking read sees the price at reservation time even under MySQL REPEATABLE READ.
            Goods product = goods.selectForUpdate(item.goodsId());
            OrderDetail line = new OrderDetail();
            line.setGoodsId(product.getId());
            line.setGoodsName(product.getName());
            line.setGoodsCover(product.getCover());
            line.setGoodsPrice(product.getPrice());
            line.setQuantity(item.quantity());
            line.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
            lines.add(line);
            subtotal = subtotal.add(line.getSubtotal());
        }
        BigDecimal fee = subtotal.compareTo(FREE_SHIPPING) >= 0 ? new BigDecimal("0.00") : SHIPPING_FEE;
        Order order = new Order();
        order.setUserId(userId);
        order.setOrderNo(BusinessNumbers.next("TCM"));
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getReceiverPhone());
        order.setReceiverAddress(Stream.of(address.getProvince(), address.getCity(), address.getDistrict(),
                address.getDetailAddress()).filter(StringUtils::hasText).collect(Collectors.joining()));
        order.setGoodsAmount(subtotal);
        order.setShippingFee(fee);
        order.setTotalAmount(subtotal.add(fee));
        require(order.getTotalAmount().precision() <= 12, 400, "订单金额超出上限");
        order.setRemark(remark);
        order.setStatus(UNPAID);
        orders.insert(order);
        lines.forEach(line -> line.setOrderId(order.getId()));
        details.batchInsert(lines);
        return detail(order.getId(), userId);
    }

    public Order detail(Long id, Long userId) {
        Order order = found(orders.selectById(id), "订单");
        checkOwner(order.getUserId(), userId);
        return withDetails(order);
    }

    public Order adminDetail(Long id) {
        return withDetails(found(orders.selectById(id), "订单"));
    }

    private Order withDetails(Order order) {
        order.setDetails(details.selectByOrderId(order.getId()));
        return order;
    }

    public List<Order> mine(Long userId, Integer status) {
        List<Order> list = orders.selectByUserId(userId, status);
        if (!list.isEmpty()) {
            Map<Long, List<OrderDetail>> grouped = details.selectByOrderIds(list.stream().map(Order::getId).toList())
                    .stream().collect(Collectors.groupingBy(OrderDetail::getOrderId));
            list.forEach(order -> order.setDetails(grouped.getOrDefault(order.getId(), List.of())));
        }
        return list;
    }

    public PageResult<Order> page(String orderNo, Integer status, int pageNum, int pageSize) {
        return new PageResult<>(orders.selectCount(orderNo, status),
                orders.selectList(orderNo, status, (pageNum - 1) * pageSize, pageSize));
    }

    @Transactional
    public Order pay(Long userId, Payment payment) {
        require(payment.orderId() != null || StringUtils.hasText(payment.orderNo()), 400, "请提供订单编号");
        Order order = found(payment.orderId() != null ? orders.lockById(payment.orderId())
                : orders.lockByOrderNo(payment.orderNo()), "订单");
        checkOwner(order.getUserId(), userId);
        require(payment.orderNo() == null || payment.orderNo().equals(order.getOrderNo()), 400, "订单编号不匹配");
        require(order.getStatus() == UNPAID, 409, "只能支付待付款订单");
        order.setPayMethod(Objects.requireNonNullElse(payment.payMethod(), PayMethod.WECHAT).name());
        order.setPayTime(LocalDateTime.now());
        return transition(order, PAID);
    }

    @Transactional
    public Order ship(Long id, String trackingNo) {
        Order order = found(orders.lockById(id), "订单");
        require(order.getStatus() == PAID, 409, "只能发货待发货订单");
        order.setTrackingNo(StringUtils.hasText(trackingNo) ? trackingNo.strip() : BusinessNumbers.next("SF"));
        order.setShipTime(LocalDateTime.now());
        return transition(order, SHIPPED);
    }

    @Transactional
    public Order receive(Long userId, Long id) {
        Order order = lockOwned(userId, id);
        require(order.getStatus() == SHIPPED, 409, "只能确认待收货订单");
        order.setReceiveTime(LocalDateTime.now());
        return transition(order, COMPLETED);
    }

    @Transactional
    public Order cancel(Long userId, Long id) {
        Order order = lockOwned(userId, id);
        require(order.getStatus() == UNPAID, 409, "只能取消待付款订单");
        restore(id);
        return transition(order, CANCELLED);
    }

    @Transactional
    public Order applyRefund(Long userId, Long id, String reason) {
        Order order = lockOwned(userId, id);
        require(Set.of(PAID, SHIPPED, COMPLETED).contains(order.getStatus()), 409, "当前订单不能申请退款");
        order.setRefundReason(reason.strip());
        order.setRefundStatus(1);
        order.setRefundRemark(null);
        order.setRefundTime(LocalDateTime.now());
        return transition(order, REFUNDING);
    }

    @Transactional
    public Order decideRefund(Long id, Decision decision) {
        Order order = found(orders.lockById(id), "订单");
        require(order.getStatus() == REFUNDING && order.getRefundStatus() == 1, 409, "没有待审核的退款申请");
        order.setRefundStatus(decision.approve() ? 2 : 3);
        order.setRefundRemark(decision.remark());
        order.setRefundTime(LocalDateTime.now());
        if (decision.approve()) {
            restore(id);
            return transition(order, REFUNDED);
        }
        int original = order.getReceiveTime() != null ? COMPLETED : order.getShipTime() != null ? SHIPPED : PAID;
        return transition(order, original);
    }

    private Order lockOwned(Long userId, Long id) {
        Order order = found(orders.lockById(id), "订单");
        checkOwner(order.getUserId(), userId);
        return order;
    }

    private Order transition(Order order, int target) {
        int previous = order.getStatus();
        order.setStatus(target);
        require(orders.updateState(order, previous) == 1, 409, "订单状态已更新");
        return orders.selectById(order.getId());
    }

    private void restore(Long orderId) {
        for (OrderDetail line : details.selectByOrderId(orderId)) {
            require(goods.restoreStock(line.getGoodsId(), line.getQuantity()) == 1, 409, "回补库存失败");
        }
    }
}
