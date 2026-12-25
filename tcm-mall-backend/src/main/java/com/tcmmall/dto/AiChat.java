package com.tcmmall.dto;

import com.tcmmall.entity.Goods;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.*;

public final class AiChat {
    private AiChat() {}

    public record Message(String role, String content) {}
    public record Request(@NotBlank(message = "请输入问题") @Size(max = 1000) String message,
                          List<Message> history) {
        public Request {
            // Retain at most ten turns. A turn starts with a user message and can include one reply.
            Deque<Message> recent = new ArrayDeque<>();
            if (history != null) {
                int questions = 0;
                for (int i = history.size() - 1; i >= 0 && questions < 10; i--) {
                    Message item = history.get(i);
                    if (item == null || item.content() == null || item.content().isBlank()) continue;
                    boolean user = "user".equals(item.role());
                    if (!user && !"assistant".equals(item.role())) continue;
                    if (!user && !recent.isEmpty() && "assistant".equals(recent.getFirst().role())) continue;
                    String text = item.content().strip();
                    if (text.length() > 1000) {
                        int end = Character.isHighSurrogate(text.charAt(999)) ? 999 : 1000;
                        text = text.substring(0, end);
                    }
                    recent.addFirst(new Message(item.role(), text));
                    if (user) questions++;
                }
            }
            if (!recent.isEmpty() && "assistant".equals(recent.getFirst().role())) recent.removeFirst();
            history = List.copyOf(recent);
        }
    }

    public record Card(Long id, String name, BigDecimal price, String cover, String effect,
                       String categoryName, String spec, int stock) {
        public static Card from(Goods item) {
            return new Card(item.getId(), item.getName(), item.getPrice(), item.getCover(), item.getEffect(),
                    item.getCategoryName(), item.getSpec(), item.getStock());
        }
    }

    public record Response(String reply, List<Card> recommendedGoods, String engine, String disclaimer) {}
    public record Suggestions(String title, List<String> questions) {}
}
