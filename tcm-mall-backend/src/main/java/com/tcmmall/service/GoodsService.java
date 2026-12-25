package com.tcmmall.service;

import com.tcmmall.dto.GoodsQuery;
import com.tcmmall.entity.Category;
import com.tcmmall.entity.Goods;
import com.tcmmall.mapper.CategoryMapper;
import com.tcmmall.mapper.GoodsMapper;
import com.tcmmall.vo.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class GoodsService {
    private final GoodsMapper goods;
    private final CategoryMapper categories;

    public PageResult<Goods> page(GoodsQuery query, Integer status) {
        require(query.minPrice() == null || query.maxPrice() == null || query.minPrice().compareTo(query.maxPrice()) <= 0,
                400, "最低价不能高于最高价");
        Set<Long> ids = query.categoryId() == null ? null : descendants(query.categoryId());
        return new PageResult<>(goods.selectCount(query, ids, status), goods.selectPage(query, ids, status));
    }

    public Goods detail(Long id) {
        Goods item = found(goods.selectById(id), "商品");
        require(item.getStatus() == 1, 404, "商品已下架");
        return item;
    }

    @Transactional
    public Goods save(Goods item, boolean creating) {
        if (creating) {
            require(StringUtils.hasText(item.getName()) && item.getCategoryId() != null && item.getPrice() != null,
                    400, "请填写商品名称、分类和价格");
        } else {
            require(item.getId() != null, 400, "缺少商品ID");
            item.setStock(null); // Only purchases and order transitions may change existing stock.
            require(item.getName() == null || !item.getName().isBlank(), 400, "商品名称不能为空");
        }
        item.setCategoryName(null);
        if (item.getCategoryId() != null) {
            Category category = found(categories.selectById(item.getCategoryId()), "分类");
            item.setCategoryName(category.getName());
        }
        if (creating) goods.insert(item);
        else require(goods.update(item) == 1, 404, "商品不存在");
        return goods.selectById(item.getId());
    }

    @Transactional
    public Category saveCategory(Category category, boolean creating) {
        Long parentId = category.getParentId();
        if (!creating) require(category.getId() != null, 400, "缺少分类ID");
        if (parentId != null && parentId != 0) {
            found(categories.selectById(parentId), "父分类");
            if (!creating) require(!descendants(category.getId()).contains(parentId), 400, "不能循环设置父分类");
        }
        if (creating) {
            categories.insert(category);
        } else {
            require(categories.update(category) == 1, 404, "分类不存在");
            goods.renameCategory(category.getId(), category.getName());
        }
        return categories.selectById(category.getId());
    }

    @Transactional
    public void deleteCategory(Long id) {
        require(descendants(id).size() == 1, 409, "请先移除子分类");
        require(categories.deleteById(id) == 1, 404, "分类不存在");
    }

    private Set<Long> descendants(Long root) {
        Map<Long, List<Long>> children = new HashMap<>();
        for (Category c : categories.selectAll()) {
            children.computeIfAbsent(c.getParentId(), ignored -> new ArrayList<>()).add(c.getId());
        }
        Set<Long> visited = new LinkedHashSet<>();
        Queue<Long> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            Long id = queue.remove();
            if (visited.add(id)) queue.addAll(children.getOrDefault(id, List.of()));
        }
        return visited;
    }
}
