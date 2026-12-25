package com.tcmmall.service;

import com.tcmmall.entity.Goods;
import com.tcmmall.entity.Purchase;
import com.tcmmall.mapper.GoodsMapper;
import com.tcmmall.mapper.PurchaseMapper;
import com.tcmmall.util.BusinessNumbers;
import com.tcmmall.vo.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class PurchaseService {
    private final PurchaseMapper purchases;
    private final GoodsMapper goods;

    @Transactional
    public Purchase add(Purchase purchase) {
        Goods item = found(goods.selectForUpdate(purchase.getGoodsId()), "商品");
        require((long) item.getStock() + purchase.getQuantity() <= Integer.MAX_VALUE, 400, "入库后库存超出上限");
        purchase.setPurchaseNo(BusinessNumbers.next("CG"));
        purchase.setGoodsName(item.getName());
        BigDecimal total = purchase.getUnitPrice().multiply(BigDecimal.valueOf(purchase.getQuantity()));
        require(total.setScale(2).precision() <= 12, 400, "采购金额超出上限");
        purchase.setTotalPrice(total);
        purchases.insert(purchase);
        require(goods.increaseStock(item.getId(), purchase.getQuantity()) == 1, 409, "采购入库失败");
        return purchases.selectById(purchase.getId());
    }

    public PageResult<Purchase> page(String goodsName, int pageNum, int pageSize) {
        return new PageResult<>(purchases.selectCount(goodsName),
                purchases.selectList(goodsName, (pageNum - 1) * pageSize, pageSize));
    }

    public Purchase getById(Long id) {
        return found(purchases.selectById(id), "采购单");
    }
}
