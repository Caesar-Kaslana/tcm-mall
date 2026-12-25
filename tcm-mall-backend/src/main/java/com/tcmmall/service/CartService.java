package com.tcmmall.service;

import com.tcmmall.dto.OrderRequests.AddCart;
import com.tcmmall.entity.Cart;
import com.tcmmall.entity.Goods;
import com.tcmmall.mapper.CartMapper;
import com.tcmmall.mapper.GoodsMapper;
import com.tcmmall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class CartService {
    private final UserMapper users;
    private final CartMapper carts;
    private final GoodsMapper goods;

    @Transactional
    public Cart add(Long userId, AddCart request) {
        users.lockById(userId);
        Cart existing = carts.selectByUserIdAndGoodsId(userId, request.goodsId());
        long total = (long) request.quantity() + (existing == null ? 0 : existing.getQuantity());
        Goods item = available(request.goodsId(), total);
        if (existing != null) {
            carts.updateQuantity(existing.getId(), userId, (int) total);
            return carts.selectById(existing.getId());
        }
        Cart row = new Cart();
        row.setUserId(userId);
        row.setGoodsId(item.getId());
        row.setGoodsName(item.getName());
        row.setGoodsCover(item.getCover());
        row.setGoodsPrice(item.getPrice());
        row.setQuantity(request.quantity());
        carts.insert(row);
        return carts.selectById(row.getId());
    }

    @Transactional
    public void update(Long userId, Long id, int quantity) {
        users.lockById(userId);
        Cart row = owned(userId, id);
        available(row.getGoodsId(), quantity);
        carts.updateQuantity(id, userId, quantity);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        users.lockById(userId);
        owned(userId, id);
        carts.deleteOwned(id, userId);
    }

    private Cart owned(Long userId, Long id) {
        Cart row = found(carts.selectById(id), "购物车记录");
        checkOwner(row.getUserId(), userId);
        return row;
    }

    private Goods available(Long goodsId, long quantity) {
        require(quantity >= 1, 400, "商品数量必须为正数");
        Goods item = found(goods.selectForUpdate(goodsId), "商品");
        require(item.getStatus() == 1 && item.getStock() >= quantity, 409, "商品库存不足或已下架");
        return item;
    }
}
