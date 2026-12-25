package com.tcmmall.interceptor;

import com.tcmmall.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

@Component
public class AiRateLimitInterceptor implements HandlerInterceptor {
    private static final long WINDOW = Duration.ofMinutes(1).toMillis();
    private static final int MAX_IPS = 20_000;
    private final Map<String, ArrayDeque<Long>> visits = new HashMap<>();
    private final int limit;
    private long nextSweep;

    public AiRateLimitInterceptor(@Value("${tcm.ai.requests-per-minute}") int limit) {
        if (limit < 1) throw new IllegalArgumentException("AI 请求限额必须为正数");
        this.limit = limit;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod) || request.isAsyncStarted()
                || request.getDispatcherType() == jakarta.servlet.DispatcherType.ASYNC) return true;
        long retryIn = reserve(request.getRemoteAddr());
        if (retryIn > 0) {
            response.setHeader("Retry-After", Long.toString((retryIn + 999) / 1000));
            throw new BusinessException(429, "请求过于频繁，请稍后再试");
        }
        return true;
    }

    private synchronized long reserve(String ip) {
        long now = System.currentTimeMillis();
        if (now >= nextSweep) {
            visits.values().removeIf(queue -> queue.peekLast() <= now - WINDOW);
            nextSweep = now + WINDOW;
        }
        if (visits.size() >= MAX_IPS && !visits.containsKey(ip)) return WINDOW;
        ArrayDeque<Long> queue = visits.computeIfAbsent(ip, ignored -> new ArrayDeque<>());
        while (!queue.isEmpty() && queue.peekFirst() <= now - WINDOW) queue.removeFirst();
        if (queue.size() >= limit) return queue.peekFirst() + WINDOW - now;
        queue.addLast(now);
        return 0;
    }
}
