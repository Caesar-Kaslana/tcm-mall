package com.tcmmall.service;

import com.tcmmall.mapper.FavoriteMapper;
import com.tcmmall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteMapper favorites;
    private final UserMapper users;
    private final GoodsService catalog;

    @Transactional
    public boolean toggle(Long userId, Long goodsId) {
        users.lockById(userId);
        if (favorites.delete(userId, goodsId) > 0) return false;
        catalog.detail(goodsId);
        favorites.insert(userId, goodsId);
        return true;
    }
}
