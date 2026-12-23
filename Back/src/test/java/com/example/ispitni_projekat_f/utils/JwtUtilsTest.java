package com.example.ispitni_projekat_f.utils;

import com.example.ispitni_projekat_f.model.dto.UserDTO;
import com.example.ispitni_projekat_f.model.entity.UserStatus;
import com.example.ispitni_projekat_f.model.entity.UserType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilsTest {
    private static final SecretKey KEY = (SecretKey) JwtUtils.loadKey(System.getenv("JWT_SECRET"));

    private static UserDTO user(UserType type) {
        return new UserDTO(7, "ana@example.com", null, "Ana", "Petrovic Ilic", type, UserStatus.ACTIVE, 0L);
    }

    private static Claims claims(String token) {
        return Jwts.parser().verifyWith(KEY).build().parseSignedClaims(token).getPayload();
    }

    @Test
    void tokenExpiresOneDayAfterItWasIssued() {
        for (UserType type : UserType.values()) {
            Claims claims = claims(JwtUtils.generateToken(user(type)));

            assertEquals(Duration.ofDays(1),
                    Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant()));
        }
    }

    @Test
    void parsesItsOwnTokens() {
        UserDTO parsed = JwtUtils.parseToken(JwtUtils.generateToken(user(UserType.ADMIN)));

        assertEquals(7, parsed.getId());
        assertEquals("Ana", parsed.getFirstName());
        assertEquals("Petrovic Ilic", parsed.getLastName());
        assertEquals(UserType.ADMIN, parsed.getUserType());
        assertEquals(UserStatus.ACTIVE, parsed.getUserStatus());
    }

    @Test
    void parsesAnonymousTokensWithoutAName() {
        UserDTO parsed = JwtUtils.parseToken(JwtUtils.generateToken(user(UserType.ANONYMOUS)));

        assertEquals(7, parsed.getId());
        assertEquals(UserType.ANONYMOUS, parsed.getUserType());
    }

    @Test
    void acceptsATokenJustBeforeItExpires() {
        Instant issuedAt = Instant.now().minus(JwtUtils.TOKEN_LIFETIME).plusSeconds(60);

        assertEquals(7, JwtUtils.parseToken(JwtUtils.generateToken(user(UserType.ADMIN), issuedAt)).getId());
    }

    @Test
    void rejectsAnExpiredToken() {
        Instant issuedAt = Instant.now().minus(JwtUtils.TOKEN_LIFETIME).minusSeconds(1);
        String token = JwtUtils.generateToken(user(UserType.ADMIN), issuedAt);

        assertThrows(ExpiredJwtException.class, () -> JwtUtils.parseToken(token));
    }

    @Test
    void rejectsATokenWithoutExpiry() {
        String token = Jwts.builder().claim("userId", 7L).claim("userType", "ADMIN").claim("userStatus", "ACTIVE")
                .signWith(KEY).compact();

        assertThrows(UnsupportedJwtException.class, () -> JwtUtils.parseToken(token));
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        SecretKey otherKey = Jwts.SIG.HS256.key().build();
        String token = Jwts.builder().claims(claims(JwtUtils.generateToken(user(UserType.ADMIN))))
                .signWith(otherKey).compact();

        assertThrows(JwtException.class, () -> JwtUtils.parseToken(token));
    }

    @Test
    void refusesAMissingOrShortKey() {
        assertThrows(IllegalStateException.class, () -> JwtUtils.loadKey(null));
        assertThrows(IllegalStateException.class, () -> JwtUtils.loadKey("a".repeat(31)));
    }
}
