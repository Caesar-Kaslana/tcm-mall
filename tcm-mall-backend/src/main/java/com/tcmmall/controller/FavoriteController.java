package com.tcmmall.controller;

import com.tcmmall.entity.Goods;
import com.tcmmall.mapper.FavoriteMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.FavoriteService;
import com.tcmmall.vo.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
public class FavoriteController {
    private final FavoriteService service;
    private final FavoriteMapper favorites;
    private final AuthContext auth;

    @GetMapping("/list")
    public Result<List<Goods>> list() {
        return Result.success(favorites.list(auth.userId()));
    }

    @PostMapping("/toggle/{goodsId}")
    public Result<Boolean> toggle(@PathVariable Long goodsId) {
        return Result.success(service.toggle(auth.userId(), goodsId));
    }

    @GetMapping("/check/{goodsId}")
    public Result<Boolean> check(@PathVariable Long goodsId) {
        return Result.success(favorites.find(auth.userId(), goodsId) != null);
    }
}
