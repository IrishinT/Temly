package com.gitlab.tirishin.temly.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    // TODO: Перейти на внедрение конфигурации через конструктор.
    @Value("${application.security.jwt.secret-key}")
    private String secretKey;

    @Value("${application.security.jwt.expiration}")
    private long jwtExpiration;

    /**
     * Генерация токена для пользователя с записью userId и версии токенов (tv) в claims
     */
    public String generateToken(Long userId, String email, long tokenVersion) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", userId);
        extraClaims.put("tv", tokenVersion);
        return buildToken(extraClaims, email, jwtExpiration);
    }

    private String buildToken(Map<String, Object> extraClaims, String subject, long expiration) {
        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSignInKey())
                .compact();
    }

    /**
     * Извлечение email (subject) из токена
     */
    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Извлечение userId из claims токена
     */
    public Long extractUserId(String token) {
        return extractClaim(token, claims -> claims.get("userId", Long.class));
    }

    /**
     * Версия токенов, с которой выдан токен. Токены без claim (выданы до введения версий) считаются версией 0
     */
    public long extractTokenVersion(String token) {
        Long version = extractClaim(token, claims -> claims.get("tv", Long.class));
        return version != null ? version : 0L;
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        // TODO: Разбирать JWT один раз и возвращать ParsedToken вместо отдельных вызовов для получения каждого поля.
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Проверка валидности токена
     */
    // TODO: Разделить проверку валидности JWT и проверку его соответствия текущему состоянию аккаунта.
    public boolean isTokenValid(String token, String userEmail) {
        // TODO: Проверить необходимость отдельной проверки срока действия, поскольку JWT-парсер уже проверяет expiration.
        final String email = extractEmail(token);
        return (email.equalsIgnoreCase(userEmail)) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private Claims extractAllClaims(String token) {
        // TODO: Создавать JWT-парсер один раз при инициализации сервиса.
        try {
            return Jwts.parser()
                    .verifyWith(getSignInKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException e) {
            throw new IllegalArgumentException("Invalid or expired JWT token", e);
        }
    }

    // TODO: Декодировать секретный ключ один раз при инициализации сервиса.
    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
