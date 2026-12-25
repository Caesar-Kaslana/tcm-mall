package com.tcmmall;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class OrderAndIdorSecurityTest extends ApiTestSupport {
    private long add(String token, int goodsId, int quantity) throws Exception {
        return ok(post("/api/cart/add"), token, Map.of("goodsId", goodsId, "quantity", quantity,
                "userId", 9999, "goodsPrice", "0.01")).get("id").asLong();
    }

    private void pay(String token, JsonNode order) throws Exception {
        JsonNode paid = ok(post("/api/order/pay"), token,
                Map.of("orderNo", order.get("orderNo").asText(), "payMethod", "ALIPAY"));
        assertThat(paid.get("status").asInt()).isOne();
        assertThat(paid.get("payMethod").asText()).isEqualTo("ALIPAY");
        assertThat(paid.get("payTime").isNull()).isFalse();
    }

    @Test
    void anotherUserCannotReadOrMutateAddressesCartsAndOrdersIncludingCheckout() throws Exception {
        String a = login("user");
        String b = register("buyerB");
        long addressB = address(b);
        long cartA = add(a, 4, 1);
        long cartB = add(b, 3, 1);
        error(403, get("/api/address/detail/1"), b, null);
        error(403, put("/api/address/update"), b, Map.of("id", 1, "userId", 5, "isDefault", 1));
        error(403, put("/api/address/default/1"), b, null);
        error(403, delete("/api/address/delete/1"), b, null);
        assertThat(read("/api/address/detail/" + addressB, b).get("isDefault").asInt()).isOne();
        error(403, put("/api/cart/update/" + cartA), b, Map.of("quantity", 2));
        error(403, delete("/api/cart/delete/" + cartA), b, null);
        error(403, post("/api/order/create"), b, Map.of("addressId", 1, "cartIds", List.of(cartB)));
        error(403, post("/api/order/create"), b, Map.of("addressId", addressB, "cartIds", List.of(cartB, cartA)));
        error(403, post("/api/order/buy-now"), b, Map.of("addressId", 1, "goodsId", 4, "quantity", 1));
        assertThat(read("/api/cart/list", a).at("/0/quantity").asInt()).isOne();
        assertThat(read("/api/cart/list", b)).hasSize(1);

        var order = buy(a, 7, 1, 1);
        long id = order.get("id").asLong();
        error(403, get("/api/order/detail/" + id), b, null);
        error(403, post("/api/order/pay"), b, Map.of("orderNo", order.get("orderNo").asText()));
        error(403, post("/api/order/pay"), b, Map.of("orderId", id));
        error(403, put("/api/order/cancel/" + id), b, null);
        error(403, put("/api/order/receive/" + id), b, null);
        error(403, post("/api/order/refund/" + id), b, Map.of("reason", "越权"));
        assertThat(read("/api/order/detail/" + id, a).get("status").asInt()).isZero();
        assertThat(read("/api/order/list", b)).isEmpty();
        String admin = login("admin");
        error(403, get("/api/order/detail/" + id), admin, null);
        assertThat(read("/api/admin/order/detail/" + id, admin).get("details")).hasSize(1);
    }

    @Test
    void cartUsesLatestPriceMergesQuantitiesAndCancelsExactlyOnce() throws Exception {
        String token = login("user");
        String admin = login("goodsadmin");
        long cart = add(token, 4, 1);
        assertThat(add(token, 4, 1)).isEqualTo(cart);
        long kept = add(token, 2, 3);
        assertThat(read("/api/cart/list", token)).hasSize(2);
        error(400, put("/api/cart/update/" + cart), token, Map.of("quantity", 0));
        error(409, put("/api/cart/update/" + cart), token, Map.of("quantity", 301));
        error(409, post("/api/cart/add"), token, Map.of("goodsId", 4, "quantity", Integer.MAX_VALUE));
        error(400, post("/api/order/create"), token, Map.of("addressId", 1, "cartIds", List.of(cart, cart)));
        ok(put("/api/admin/goods/update"), admin, Map.of("id", 4, "price", new BigDecimal("49.50")));
        int stock = stock(4), sold = sales(4);
        var order = ok(post("/api/order/create"), token, Map.of("addressId", 1, "remark", "请轻放",
                "cartIds", List.of(cart), "totalAmount", 1));
        assertThat(order.get("orderNo").asText()).matches("TCM[0-9]{20}");
        assertThat(order.at("/details/0/goodsPrice").decimalValue()).isEqualByComparingTo("49.50");
        assertThat(order.at("/details/0/quantity").asInt()).isEqualTo(2);
        assertThat(order.get("goodsAmount").decimalValue()).isEqualByComparingTo("99.00");
        assertThat(order.get("shippingFee").decimalValue()).isEqualByComparingTo("12.00");
        assertThat(order.get("totalAmount").decimalValue()).isEqualByComparingTo("111.00");
        assertThat(order.get("remark").asText()).isEqualTo("请轻放");
        assertThat(read("/api/cart/list", token).at("/0/id").asLong()).isEqualTo(kept);
        assertThat(stock(4)).isEqualTo(stock - 2);
        assertThat(sales(4)).isEqualTo(sold + 2);
        long id = order.get("id").asLong();
        ok(put("/api/order/cancel/" + id), token, null);
        error(409, put("/api/order/cancel/" + id), token, null);
        error(409, post("/api/order/pay"), token, Map.of("id", id));
        assertThat(stock(4)).isEqualTo(stock);
        assertThat(sales(4)).isEqualTo(sold);
    }

    @Test
    void cartFailureRollsBackEarlierDeductionsAndRetainsAllRows() throws Exception {
        String token = login("user");
        long first = add(token, 1, 2);
        long last = add(token, 5, 8);
        int initial = stock(1), initialSales = sales(1);
        int count = db.queryForObject("SELECT COUNT(*) FROM `order`", Integer.class);
        db.update("UPDATE goods SET stock=7 WHERE id=5");
        error(409, post("/api/order/create"), token, Map.of("addressId", 1, "cartIds", List.of(first, last)));
        assertThat(stock(1)).isEqualTo(initial);
        assertThat(sales(1)).isEqualTo(initialSales);
        assertThat(read("/api/cart/list", token)).hasSize(2);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM `order`", Integer.class)).isEqualTo(count);
        db.update("UPDATE goods SET status=0 WHERE id=5");
        error(409, post("/api/order/buy-now"), token, Map.of("addressId", 1, "goodsId", 5, "quantity", 1));
        error(400, post("/api/order/buy-now"), token, Map.of("addressId", 1, "goodsId", 5, "quantity", -1));
    }

    @Test
    void shippingBoundaryPaymentTrackingRefundDenialAndApproval() throws Exception {
        String token = login("user");
        String admin = login("orderadmin");
        int available = stock(6), sold = sales(6);
        var order = buy(token, 6, 1, 1);
        assertThat(order.get("goodsAmount").decimalValue()).isEqualByComparingTo("199");
        assertThat(order.get("shippingFee").decimalValue()).isEqualByComparingTo("0");
        assertThat(order.get("totalAmount").decimalValue()).isEqualByComparingTo("199");
        long id = order.get("id").asLong();
        String refund = "/api/order/refund/" + id;
        String approval = "/api/admin/order/refund/" + id;
        String ship = "/api/admin/order/ship/" + id;
        error(409, put(ship), admin, null);
        error(409, post(refund), token, Map.of("reason", "重复"));
        error(400, post("/api/order/pay"), token, Map.of("id", id, "payMethod", "CASH"));
        pay(token, order);
        error(409, post("/api/order/pay"), token, Map.of("orderId", id));
        error(409, put("/api/order/cancel/" + id), token, null);
        error(400, post(refund), token, Map.of("reason", "  "));
        ok(post(refund), token, Map.of("reason", "更改地址"));
        error(409, put(ship), admin, null);
        var rejected = ok(put(approval), admin, Map.of("approve", false, "remark", "已联系买家"));
        assertThat(rejected.get("status").asInt()).isOne();
        assertThat(rejected.get("refundStatus").asInt()).isEqualTo(3);
        assertThat(rejected.get("refundRemark").asText()).isEqualTo("已联系买家");
        assertThat(stock(6)).isEqualTo(available - 1);
        var shipped = ok(put(ship), admin, Map.of("trackingNo", "SF1234567890"));
        assertThat(shipped.get("trackingNo").asText()).isEqualTo("SF1234567890");
        var pending = ok(post(refund), token, Map.of("reason", "退货"));
        assertThat(pending.get("status").asInt()).isEqualTo(5);
        assertThat(pending.get("refundStatus").asInt()).isOne();
        assertThat(pending.get("refundReason").asText()).isEqualTo("退货");
        error(409, put("/api/order/receive/" + id), token, null);
        error(403, put(approval), token, Map.of("approve", true));
        var returned = ok(put(approval), admin, Map.of("approve", true, "remark", "已同意"));
        assertThat(returned.get("status").asInt()).isEqualTo(6);
        assertThat(returned.get("refundStatus").asInt()).isEqualTo(2);
        assertThat(returned.get("refundTime").isNull()).isFalse();
        error(409, put(approval), admin, Map.of("approve", true));
        assertThat(stock(6)).isEqualTo(available);
        assertThat(sales(6)).isEqualTo(sold);
    }

    @Test
    void completedOrderReviewIsBoundToBuyerAndItemAndAggregatesAreRefreshed() throws Exception {
        String token = login("user");
        String admin = login("admin");
        var order = buy(token, 7, 1, 1);
        long id = order.get("id").asLong();
        var request = Map.of("orderId", id, "goodsId", 7, "rating", 5, "content", "独立包装很方便。");
        error(409, post("/api/review/add"), token, request);
        pay(token, order);
        var shipped = ok(put("/api/admin/order/ship/" + id), admin, null);
        assertThat(shipped.get("trackingNo").asText()).startsWith("SF");
        ok(put("/api/order/receive/" + id), token, null);
        assertThat(read("/api/order/detail/" + id, token).at("/details/0/reviewed").asBoolean(true)).isFalse();
        error(403, post("/api/review/add"), admin, request);
        error(400, post("/api/review/add"), token, Map.of("orderId", id, "goodsId", 1, "rating", 4, "content", "其他商品"));
        var review = ok(post("/api/review/add"), token, request);
        long reviewId = review.get("id").asLong();
        error(409, post("/api/review/add"), token, request);
        assertThat(read("/api/review/my", token).at("/0/id").asLong()).isEqualTo(reviewId);
        var product = read("/api/goods/detail/7", null);
        assertThat(product.get("rating").decimalValue()).isEqualByComparingTo("4.50");
        assertThat(product.get("reviewCount").asInt()).isEqualTo(2);
        ok(put("/api/admin/review/reply/" + reviewId), admin, Map.of("reply", "感谢反馈"));
        var publicReviews = read("/api/goods/7/reviews", null);
        assertThat(publicReviews.get("averageRating").decimalValue()).isEqualByComparingTo("4.5");
        assertThat(publicReviews.at("/list/0/reply").asText()).isEqualTo("感谢反馈");
        assertThat(publicReviews.toString()).doesNotContain("userId", "orderId", "username");
        ok(delete("/api/admin/review/delete/" + reviewId), admin, null);
        assertThat(read("/api/review/my", token).toString()).doesNotContain("独立包装很方便");
        assertThat(read("/api/order/detail/" + id, token).at("/details/0/reviewed").asBoolean()).isTrue();
        var completed = read("/api/order/list?status=3", token);
        assertThat(completed.at("/0/id").asLong()).isEqualTo(id);
        assertThat(completed.at("/0/details/0/reviewed").asBoolean()).isTrue();
        error(409, post("/api/review/add"), token, request);
        assertThat(read("/api/goods/detail/7", null).get("rating").decimalValue()).isEqualByComparingTo("4.00");
        assertThat(read("/api/goods/7/reviews", null).get("reviewCount").asInt()).isOne();
        ok(post("/api/order/refund/" + id), token, Map.of("reason", "申请售后"));
        var rejected = ok(put("/api/admin/order/refund/" + id), admin, Map.of("approve", false));
        assertThat(rejected.get("status").asInt()).isEqualTo(3);
    }

    @Test
    void concurrentBuyersNeverOversellAndDuplicateRefundsOnlyRestoreOnce() throws Exception {
        String[] tokens = {login("admin"), login("goodsadmin"), login("orderadmin"), login("user")};
        long[] addresses = {address(tokens[0]), address(tokens[1]), address(tokens[2]), 1L};
        int initialSales = sales(5);
        db.update("UPDATE goods SET stock=2 WHERE id=5");
        var statuses = race(8, i -> () -> call(post("/api/order/buy-now"), tokens[i % 4],
                Map.of("addressId", addresses[i % 4], "goodsId", 5, "quantity", 1))
                .andReturn().getResponse().getStatus());
        assertThat(statuses).containsExactlyInAnyOrder(200, 200, 409, 409, 409, 409, 409, 409);
        assertThat(stock(5)).isZero();
        assertThat(sales(5)).isEqualTo(initialSales + 2);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM `order`", Integer.class)).isEqualTo(10);

        int stockBefore = stock(8);
        var decisions = race(4, i -> () -> call(put("/api/admin/order/refund/5"), tokens[0],
                Map.of("approve", true)).andReturn().getResponse().getStatus());
        assertThat(decisions).containsExactlyInAnyOrder(200, 409, 409, 409);
        assertThat(stock(8)).isEqualTo(stockBefore + 2);
    }

    private List<Integer> race(int count, IntFunction<Callable<Integer>> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CyclicBarrier barrier = new CyclicBarrier(count);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Callable<Integer> action = task.apply(i);
                results.add(pool.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return action.call();
                }));
            }
            List<Integer> statuses = new ArrayList<>();
            for (var future : results) statuses.add(future.get(30, TimeUnit.SECONDS));
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }
}
