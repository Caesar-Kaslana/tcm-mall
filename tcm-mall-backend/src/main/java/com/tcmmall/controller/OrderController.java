package com.tcmmall.controller;

import com.tcmmall.dto.OrderRequests.*;
import com.tcmmall.entity.Order;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.OrderService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {
    private final AuthContext auth;
    private final OrderService orders;

    @PostMapping("/create")
    public Result<Order> create(@Valid @RequestBody Checkout request) {
        return Result.success(orders.checkout(auth.userId(), request));
    }

    @PostMapping("/buy-now")
    public Result<Order> buyNow(@Valid @RequestBody BuyNow request) {
        return Result.success(orders.buyNow(auth.userId(), request));
    }

    @GetMapping("/list")
    public Result<List<Order>> list(@RequestParam(required = false) @Min(0) @Max(6) Integer status) {
        return Result.success(orders.mine(auth.userId(), status));
    }

    @GetMapping("/detail/{id}")
    public Result<Order> detail(@PathVariable Long id) {
        return Result.success(orders.detail(id, auth.userId()));
    }

    @PostMapping("/pay")
    public Result<Order> pay(@Valid @RequestBody Payment request) {
        return Result.success(orders.pay(auth.userId(), request));
    }

    @PutMapping("/receive/{id}")
    public Result<Order> receive(@PathVariable Long id) {
        return Result.success(orders.receive(auth.userId(), id));
    }

    @PutMapping("/cancel/{id}")
    public Result<Order> cancel(@PathVariable Long id) {
        return Result.success(orders.cancel(auth.userId(), id));
    }

    @PostMapping("/refund/{id}")
    public Result<Order> refund(@PathVariable Long id, @Valid @RequestBody Refund request) {
        return Result.success(orders.applyRefund(auth.userId(), id, request.reason()));
    }
}
