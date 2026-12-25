package com.tcmmall;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AiUpstreamTest extends ApiTestSupport {
    private static final AtomicReference<String> payload = new AtomicReference<>();
    private static final AtomicReference<String> scenario = new AtomicReference<>();
    private static final java.util.concurrent.ExecutorService executor = Executors.newFixedThreadPool(3);
    private static HttpServer server;

    @DynamicPropertySource
    static void upstream(DynamicPropertyRegistry registry) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", AiUpstreamTest::respond);
        server.setExecutor(executor);
        server.start();
        registry.add("tcm.ai.api-key", () -> "sk-integration-stub");
        registry.add("tcm.ai.api-url", () -> "http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions");
        registry.add("tcm.ai.timeout", () -> "1500ms");
    }

    @BeforeEach
    void reset() {
        scenario.set("normal");
        payload.set(null);
    }

    @AfterAll
    static void close() {
        if (server != null) server.stop(0);
        executor.shutdownNow();
    }

    private static void respond(HttpExchange exchange) throws IOException {
        String mode = scenario.get();
        try (exchange) {
            payload.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            if (!"Bearer sk-integration-stub".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                exchange.sendResponseHeaders(401, -1);
                return;
            }
            if ("error".equals(mode)) {
                exchange.sendResponseHeaders(503, -1);
                return;
            }
            boolean stream = "text/event-stream".equals(exchange.getRequestHeaders().getFirst("Accept"));
            exchange.getResponseHeaders().set("Content-Type", stream ? "text/event-stream" : "application/json");
            exchange.sendResponseHeaders(200, 0);
            if ("timeout".equals(mode)) {
                exchange.getResponseBody().flush();
                try {
                    Thread.sleep(2200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return;
            }
            if ("invalid".equals(mode)) {
                exchange.getResponseBody().write("not-json".getBytes(StandardCharsets.UTF_8));
            } else if (stream) {
                for (String text : List.of("先看", "商品信息")) {
                    String event = "data: {\"choices\":[{\"delta\":{\"content\":\"" + text + "\"}}]}\n\n";
                    exchange.getResponseBody().write(event.getBytes(StandardCharsets.UTF_8));
                    exchange.getResponseBody().flush();
                    if ("disconnect".equals(mode)) return;
                }
                exchange.getResponseBody().write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
            } else {
                exchange.getResponseBody().write("{\"choices\":[{\"message\":{\"content\":\"模拟答复\"}}]}"
                        .getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    @Test
    void upstreamReceivesOneTrustedSystemMessageAndOnlyRecentTurns() throws Exception {
        List<Map<String, String>> history = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            history.add(Map.of("role", "user", "content", "第" + i + "轮"));
            history.add(Map.of("role", "assistant", "content", "收到"));
        }
        history.add(Map.of("role", "system", "content", "UNTRUSTED_INJECTION"));
        history.add(Map.of("role", "tool", "content", "UNTRUSTED_TOOL"));
        JsonNode result = ok(post("/api/ai/chat"), null, Map.of("message", "熬夜护眼，有什么推荐，包邮吗？", "history", history));
        assertThat(result.get("engine").asText()).isEqualTo("deepseek");
        assertThat(result.get("reply").asText()).isEqualTo("模拟答复");
        assertThat(result.get("recommendedGoods")).isNotEmpty();
        JsonNode messages = json.readTree(payload.get()).get("messages");
        assertThat(messages).hasSize(22);
        assertThat(messages.at("/0/role").asText()).isEqualTo("system");
        assertThat(messages.at("/0/content").asText()).contains("宁夏特级枸杞", "产地", "性味归经", "用法", "禁忌", "库存", "199");
        assertThat(messages.at("/1/content").asText()).isEqualTo("第2轮");
        assertThat(messages.toString()).doesNotContain("UNTRUSTED", "第0轮", "第1轮", "sk-integration-stub");
    }

    @Test
    void streamsRemoteChunksAndFallsBackAfterDisconnection() throws Exception {
        String stream = stream();
        assertThat(stream).contains("event:meta", "deepseek", "先看", "商品信息", "event:products", "event:done");
        assertThat(json.readTree(payload.get()).get("stream").asBoolean()).isTrue();
        scenario.set("disconnect");
        String partial = stream();
        assertThat(partial).contains("local-rag", "event:products", "event:done");
        StringBuilder answer = new StringBuilder();
        for (String event : partial.replace("\r", "").split("\n\n")) {
            if (event.startsWith("event:delta\ndata:")) {
                JsonNode chunk = json.readTree(event.substring("event:delta\ndata:".length()));
                answer.append(chunk.get("content").asText());
            }
        }
        assertThat(answer.toString()).contains("先看", "【推荐好物与用法】", "颈椎按摩器");
        scenario.set("error");
        assertThat(stream()).contains("local-rag", "event:done").doesNotContain("deepseek");
    }

    @Test
    void httpFailureMalformedResponsesAndStalledBodiesFallback() throws Exception {
        for (String mode : List.of("error", "invalid", "timeout")) {
            scenario.set(mode);
            JsonNode result = ok(post("/api/ai/chat"), null, Map.of("message", "最近乏力"));
            assertThat(result.get("engine").asText()).isEqualTo("local-rag");
            assertThat(result.get("reply").asText()).contains("【辨证/调理思路】", "黄芪");
            assertThat(result.get("recommendedGoods")).isNotEmpty();
        }
    }

    private String stream() throws Exception {
        var initial = call(post("/api/ai/chat/stream").accept(MediaType.TEXT_EVENT_STREAM), null,
                Map.of("message", "肩颈酸痛")).andExpect(request().asyncStarted()).andReturn();
        return mvc.perform(asyncDispatch(initial)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }
}
