package com.example.bank.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    public static final String USER_ID_CLAIM = "USER_ID";

    private final SecretKey key;
    private final Duration ttl;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.getSecret()));
        this.ttl = properties.getTtl();
        this.clock = clock;
    }

    public String generateToken(Long userId) {
        Instant now = clock.instant();
        return Jwts.builder()
                .claim(USER_ID_CLAIM, userId)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    /**
     * @throws JwtException if the token is malformed, expired or has an invalid signature
     */
    public Long extractUserId(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .setClock(() -> Date.from(clock.instant()))
                .build()
                .parseClaimsJws(token)
                .getBody();
        Long userId = claims.get(USER_ID_CLAIM, Long.class);
        if (userId == null) {
            throw new JwtException("Token has no " + USER_ID_CLAIM + " claim");
        }
        return userId;
    }

    public Duration getTtl() {
        return ttl;
    }
}
