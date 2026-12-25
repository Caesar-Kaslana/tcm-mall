package com.tcmmall.service;

import com.tcmmall.entity.*;
import com.tcmmall.mapper.*;
import com.tcmmall.vo.PageResult;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final OrderMapper orders;
    private final OrderDetailMapper details;
    private final UserMapper users;
    private final GoodsMapper goods;
    private final ReviewMapper reviews;
    private final GoodsService catalog;

    public record AddReview(@NotNull @Positive Long orderId, @NotNull @Positive Long goodsId,
                            @NotNull @Min(1) @Max(5) Integer rating, @NotBlank @Size(max = 2000) String content) {}
    public record Reply(@NotBlank @Size(max = 2000) String reply) {}
    public record PublicReview(Long id, String nickname, int rating, String content, String reply,
                               LocalDateTime createTime) {}
    public record Reviews(BigDecimal averageRating, int reviewCount, List<PublicReview> list) {}

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Review add(Long userId, AddReview request) {
        Order order = found(orders.lockById(request.orderId()), "订单");
        checkOwner(order.getUserId(), userId);
        require(order.getStatus() == 3, 409, "只能评价已完成的订单");
        var item = details.selectByOrderId(order.getId()).stream()
                .filter(line -> request.goodsId().equals(line.getGoodsId())).findFirst();
        require(item.isPresent(), 400, "订单中没有此商品");
        found(goods.selectForUpdate(request.goodsId()), "商品");
        User user = found(users.selectById(userId), "用户");
        Review review = new Review();
        review.setOrderId(order.getId());
        review.setUserId(userId);
        review.setUsername(user.getUsername());
        review.setNickname(user.getNickname());
        review.setGoodsId(request.goodsId());
        review.setGoodsName(item.orElseThrow().getGoodsName());
        review.setRating(request.rating());
        review.setContent(request.content().strip());
        reviews.insert(review);
        goods.refreshRating(request.goodsId());
        return reviews.selectById(review.getId());
    }

    @Transactional(readOnly = true)
    public Reviews publicList(Long goodsId, int pageNum, int pageSize) {
        Goods product = catalog.detail(goodsId);
        List<PublicReview> list = reviews.selectPage(goodsId, null, (pageNum - 1) * pageSize, pageSize)
                .stream().map(r -> new PublicReview(r.getId(), r.getNickname(), r.getRating(),
                        r.getContent(), r.getReply(), r.getCreateTime())).toList();
        return new Reviews(product.getRating(), product.getReviewCount(), list);
    }

    public PageResult<Review> page(Long goodsId, String keyword, int pageNum, int pageSize) {
        return new PageResult<>(reviews.count(goodsId, keyword),
                reviews.selectPage(goodsId, keyword, (pageNum - 1) * pageSize, pageSize));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Long id) {
        Review review = found(reviews.selectById(id), "评价");
        found(goods.selectForUpdate(review.getGoodsId()), "商品");
        require(reviews.hide(id) == 1, 404, "评价不存在");
        goods.refreshRating(review.getGoodsId());
    }
}
