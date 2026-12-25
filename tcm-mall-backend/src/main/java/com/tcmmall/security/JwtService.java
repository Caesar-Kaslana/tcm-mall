package com.tcmmall.security;

import com.tcmmall.entity.User;
import com.tcmmall.exception.BusinessException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Service
public class JwtService {
    private static final String ISSUER = "tcm-mall";
    private final SecretKey key;
    private final JwtParser parser;
    private final Duration expiration;

    public JwtService(@Value("${tcm.jwt.secret}") String secret,
                      @Value("${tcm.jwt.expiration}") Duration expiration) {
        if (secret.isBlank()) {
            log.warn("未设置 JWT_SECRET，使用进程临时密钥。重启会注销全部会话，多实例部署请配置统一密钥。");
            key = Jwts.SIG.HS256.key().build();
        } else {
            key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        }
        parser = Jwts.parser().requireIssuer(ISSUER).verifyWith(key).build();
        this.expiration = expiration;
    }

    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder().issuer(ISSUER).subject(user.getId().toString())
                .id(UUID.randomUUID().toString()).claim("version", user.getTokenVersion())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plus(expiration)))
                .signWith(key).compact();
    }

    public Identity parse(String header) {
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7) || header.length() > 4096) {
            throw new BusinessException(401, "请先登录");
        }
        try {
            Claims claims = parser.parseSignedClaims(header.substring(7).trim()).getPayload();
            Long version = claims.get("version", Long.class);
            if (version == null || claims.getExpiration() == null) {
                throw new JwtException("Missing required claims");
            }
            return new Identity(Long.parseLong(claims.getSubject()), version);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
    }

    public record Identity(long userId, long version) {}
}
