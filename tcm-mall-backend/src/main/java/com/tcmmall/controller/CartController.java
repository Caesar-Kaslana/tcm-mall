package com.tcmmall.controller;

import com.tcmmall.dto.OrderRequests.AddCart;
import com.tcmmall.dto.OrderRequests.Quantity;
import com.tcmmall.entity.Cart;
import com.tcmmall.mapper.CartMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.CartService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final AuthContext auth;
    private final CartService service;
    private final CartMapper carts;

    @GetMapping("/list")
    public Result<List<Cart>> list() {
        return Result.success(carts.selectByUserId(auth.userId()));
    }

    @PostMapping("/add")
    public Result<Cart> add(@Valid @RequestBody AddCart request) {
        return Result.success(service.add(auth.userId(), request));
    }

    @PutMapping("/update/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Quantity request) {
        service.update(auth.userId(), id, request.quantity());
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(auth.userId(), id);
        return Result.success();
    }
}
