package com.tcmmall.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcmmall.config.AiProperties;
import com.tcmmall.dto.AiChat.Message;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Only handles the upstream protocol. No user-supplied roles or URLs are accepted here. */
@Component
@RequiredArgsConstructor
public class DeepSeekClient {
    private static final int MAX_BODY = 1_048_576;
    private final ObjectMapper json;
    private final AiProperties config;
    private final ScheduledThreadPoolExecutor aiTimeouts;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public String chat(List<Message> messages) throws IOException, InterruptedException {
        return request(messages, false, body -> {
            byte[] bytes = body.readNBytes(MAX_BODY + 1);
            if (bytes.length > MAX_BODY) throw new IOException("Response too large");
            JsonNode root = json.readTree(bytes);
            String reply = root == null ? "" : root.at("/choices/0/message/content").asText("");
            if (reply.isBlank()) throw new IOException("Empty response");
            return reply;
        });
    }

    public void stream(List<Message> messages, Consumer<String> delta) throws IOException, InterruptedException {
        request(messages, true, body -> {
            BufferedReader lines = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8));
            boolean content = false;
            int size = 0;
            for (String line; (line = lines.readLine()) != null;) {
                size += line.length();
                if (size > MAX_BODY) throw new IOException("Stream too large");
                if (!line.startsWith("data:")) continue;
                String data = line.substring(5).strip();
                if (data.isEmpty()) continue;
                if ("[DONE]".equals(data)) {
                    if (!content) throw new IOException("Empty stream");
                    return null;
                }
                JsonNode event = json.readTree(data);
                if (event.has("error")) throw new IOException("Stream error");
                String chunk = event.at("/choices/0/delta/content").asText("");
                if (chunk.isEmpty()) continue;
                delta.accept(chunk);
                content = true;
            }
            throw new EOFException("Incomplete stream");
        });
    }

    @FunctionalInterface
    private interface Reader<T> {
        T read(InputStream body) throws IOException;
    }

    private <T> T request(List<Message> messages, boolean stream, Reader<T> reader)
            throws IOException, InterruptedException {
        byte[] payload = json.writeValueAsBytes(Map.of("model", config.model(), "messages", messages,
                "stream", stream, "max_tokens", 1500, "temperature", 0.3,
                "thinking", Map.of("type", "disabled")));
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.apiUrl()))
                .timeout(config.timeout()).header("Content-Type", "application/json")
                .header("Accept", stream ? "text/event-stream" : "application/json")
                .header("Authorization", "Bearer " + config.apiKey().strip())
                .POST(HttpRequest.BodyPublishers.ofByteArray(payload)).build();
        long deadline = System.nanoTime() + config.timeout().toNanos();
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream body = response.body()) {
            if (response.statusCode() != 200) throw new IOException("Remote unavailable");
            // HttpRequest.timeout stops at headers with ofInputStream. Also bound blocked body reads.
            var guard = aiTimeouts.schedule(() -> closeBody(body), Math.max(0L, deadline - System.nanoTime()),
                    TimeUnit.NANOSECONDS);
            try {
                return reader.read(body);
            } finally {
                guard.cancel(false);
            }
        }
    }

    private static void closeBody(InputStream body) {
        try {
            body.close();
        } catch (IOException ignored) {
            // The reader observes the interrupted connection.
        }
    }
}
