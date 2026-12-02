package com.example.bank.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "c2VjcmV0LWtleS1mb3ItYmFuay1zZXJ2aWNlLWRlbW8tY2hhbmdlLWl0LWluLXByb2Q=";
    private static final String OTHER_SECRET = "YW5vdGhlci1zZWNyZXQta2V5LWZvci1iYW5rLXNlcnZpY2UtdGVzdHMtMTIzNDU2Nzg=";
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void tokenContainsUserId() {
        JwtService service = jwtService(SECRET, NOW);

        String token = service.generateToken(42L);

        assertThat(service.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void tokenIsValidUntilTtlEnds() {
        String token = jwtService(SECRET, NOW).generateToken(42L);

        JwtService almostExpired = jwtService(SECRET, Clock.offset(NOW, Duration.ofMinutes(59)));

        assertThat(almostExpired.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void expiredTokenIsRejected() {
        String token = jwtService(SECRET, NOW).generateToken(42L);

        JwtService twoHoursLater = jwtService(SECRET, Clock.offset(NOW, Duration.ofHours(2)));

        assertThatThrownBy(() -> twoHoursLater.extractUserId(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String foreignToken = jwtService(OTHER_SECRET, NOW).generateToken(42L);

        assertThatThrownBy(() -> jwtService(SECRET, NOW).extractUserId(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService(SECRET, NOW).generateToken(42L);
        String[] parts = token.split("\\.");
        // payload with USER_ID = 1 instead of 42, signature is left from the original token
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"USER_ID\":1,\"iat\":1767261600,\"exp\":1767265200}".getBytes());
        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThatThrownBy(() -> jwtService(SECRET, NOW).extractUserId(forged))
                .isInstanceOf(JwtException.class);
    }

    private static JwtService jwtService(String secret, Clock clock) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setTtl(Duration.ofHours(1));
        return new JwtService(properties, clock);
    }
}
