package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.annotation.RequirePermission;
import com.tcmmall.entity.Review;
import com.tcmmall.mapper.ReviewMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.ReviewService;
import com.tcmmall.vo.PageResult;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.tcmmall.exception.BusinessException.require;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewController {
    private final AuthContext auth;
    private final ReviewService service;
    private final ReviewMapper reviews;

    @PublicApi
    @GetMapping("/goods/{id}/reviews")
    public Result<ReviewService.Reviews> list(@PathVariable Long id,
            @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return Result.success(service.publicList(id, pageNum, pageSize));
    }

    @PostMapping("/review/add")
    public Result<Review> add(@Valid @RequestBody ReviewService.AddReview request) {
        return Result.success(service.add(auth.userId(), request));
    }

    @GetMapping("/review/my")
    public Result<List<Review>> mine() {
        return Result.success(reviews.selectByUserId(auth.userId()));
    }

    @RequirePermission("review:manage")
    @GetMapping("/admin/review/list")
    public Result<PageResult<Review>> adminList(@RequestParam(required = false) Long goodsId,
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(1000) int pageSize) {
        return Result.success(service.page(goodsId, keyword, pageNum, pageSize));
    }

    @RequirePermission("review:manage")
    @PutMapping("/admin/review/reply/{id}")
    public Result<Void> reply(@PathVariable Long id, @Valid @RequestBody ReviewService.Reply request) {
        require(reviews.reply(id, request.reply().strip()) == 1, 404, "评价不存在");
        return Result.success();
    }

    @RequirePermission("review:manage")
    @DeleteMapping("/admin/review/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.success();
    }
}
