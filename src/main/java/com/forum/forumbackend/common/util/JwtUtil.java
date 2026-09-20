package com.forum.forumbackend.common.util;

import com.forum.forumbackend.common.context.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * JWT 工具类。
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${forum.jwt.secret}")
    private String secret;

    @Value("${forum.jwt.expiration:86400000}")
    private long expiration;

    @Value("${forum.jwt.prefix:Bearer }")
    private String prefix;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public String generate(LoginUser user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(user.getUserId()))
                .claim("nickname", user.getNickname())
                .claim("role", user.getRole())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiration))
                .signWith(key())
                .compact();
    }

    /** 解析 Token，非法/过期返回 null。 */
    public LoginUser parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            Claims claims = Jwts.parser().verifyWith(key()).build()
                    .parseSignedClaims(token).getPayload();
            return new LoginUser(Long.valueOf(claims.getSubject()),
                    claims.get("nickname", String.class),
                    claims.get("role", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Token 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /** 从 Authorization 头剥离前缀。 */
    public String resolve(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            return null;
        }
        if (prefix != null && !prefix.isBlank() && headerValue.startsWith(prefix)) {
            return headerValue.substring(prefix.length()).trim();
        }
        return headerValue.trim();
    }
}
