package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.config.AiProperties;
import com.tcmmall.dto.AiChat.*;
import com.tcmmall.exception.BusinessException;
import com.tcmmall.service.TcmAiService;
import com.tcmmall.vo.Result;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@PublicApi
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final TcmAiService ai;
    private final ThreadPoolTaskExecutor aiExecutor;
    private final AiProperties properties;

    @GetMapping("/suggestions")
    public Result<List<Suggestions>> suggestions() {
        return Result.success(List.of(
                new Suggestions("症状调理", List.of("经常熬夜，眼睛干涩，有什么茶饮？", "低头族肩颈酸痛，怎么挑选按摩器？")),
                new Suggestions("体质养生", List.of("容易疲劳乏力，黄芪和人参怎么选？", "湿气重，陈皮和薏米茶有什么区别？")),
                new Suggestions("送礼推荐", List.of("送长辈的本草礼盒有哪些？", "想给父母挑一款新会陈皮。")),
                new Suggestions("商城服务", List.of("多少钱包邮？", "怎么下单和支付？", "已发货如何申请退款？"))));
    }

    @PostMapping("/chat")
    public Result<Response> chat(@Valid @RequestBody Request request) {
        return Result.success(ai.chat(request));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody Request request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        SseEmitter emitter = new SseEmitter(properties.timeout().toMillis() + 10_000L);
        try {
            aiExecutor.execute(() -> ai.stream(request, emitter));
        } catch (TaskRejectedException e) {
            throw new BusinessException(429, "导购服务繁忙，请稍后再试");
        }
        return emitter;
    }
}
