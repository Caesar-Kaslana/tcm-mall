package com.tcmmall.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Locale;

@ConfigurationProperties("tcm.ai")
public record AiProperties(String apiKey, String apiUrl, String model, Duration timeout) {
    public boolean configured() {
        if (apiKey == null || apiKey.isBlank()) return false;
        String token = apiKey.strip().toLowerCase(Locale.ROOT).replaceFirst("^sk-", "");
        return !token.isBlank() && !token.matches("[x*._-]+")
                && !token.matches(".*(your|placeholder|replace|example|dummy|changeme|请填写|替换|填入|密钥).*")
                && !token.equals("deepseek-api-key") && !token.contains("${") && !token.startsWith("<");
    }
}
