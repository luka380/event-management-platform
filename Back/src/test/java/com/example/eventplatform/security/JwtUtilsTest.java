package com.example.eventplatform.security;

import com.example.eventplatform.model.entity.AnonymousUser;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.security.JwtUtils.Kind;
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
    private static final SecretKey KEY = JwtUtils.loadKey(System.getenv("JWT_SECRET"));

    private static RegisteredUser user() {
        RegisteredUser user = new RegisteredUser();
        user.setId(7L);
        user.setTokenVersion(3);
        return user;
    }

    private static AnonymousUser visitor() {
        AnonymousUser visitor = new AnonymousUser();
        visitor.setId(8L);
        return visitor;
    }

    private static Claims claims(String token) {
        return Jwts.parser().verifyWith(KEY).build().parseSignedClaims(token).getPayload();
    }

    private static Duration lifetime(BaseUser user) {
        Claims claims = claims(JwtUtils.generateToken(user));
        return Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant());
    }

    @Test
    void loginExpiresAfterOneDayAndVisitorAfterOneYear() {
        assertEquals(Duration.ofDays(1), lifetime(user()));
        assertEquals(Duration.ofDays(365), lifetime(visitor()));
    }

    @Test
    void parsesItsOwnTokens() {
        assertEquals(new JwtUtils.Token(Kind.LOGIN, 7, 3),
                JwtUtils.parseToken(JwtUtils.generateToken(user()), Kind.LOGIN));
        assertEquals(new JwtUtils.Token(Kind.VISITOR, 8, 0),
                JwtUtils.parseToken(JwtUtils.generateToken(visitor()), Kind.VISITOR));
    }

    @Test
    void aVisitorTokenIsNotALogin() {
        String visitorToken = JwtUtils.generateToken(visitor());
        String loginToken = JwtUtils.generateToken(user());

        assertThrows(UnsupportedJwtException.class, () -> JwtUtils.parseToken(visitorToken, Kind.LOGIN));
        assertThrows(UnsupportedJwtException.class, () -> JwtUtils.parseToken(loginToken, Kind.VISITOR));
    }

    @Test
    void acceptsATokenJustBeforeItExpires() {
        Instant issuedAt = Instant.now().minus(JwtUtils.TOKEN_LIFETIME).plusSeconds(60);

        assertEquals(7, JwtUtils.parseToken(JwtUtils.generateToken(user(), issuedAt), Kind.LOGIN).userId());
    }

    @Test
    void rejectsAnExpiredToken() {
        Instant issuedAt = Instant.now().minus(JwtUtils.TOKEN_LIFETIME).minusSeconds(1);
        String token = JwtUtils.generateToken(user(), issuedAt);

        assertThrows(ExpiredJwtException.class, () -> JwtUtils.parseToken(token, Kind.LOGIN));
    }

    @Test
    void rejectsATokenWithoutExpiry() {
        String token = Jwts.builder().subject("7").claim("kind", "LOGIN").claim("version", 3).signWith(KEY).compact();

        assertThrows(UnsupportedJwtException.class, () -> JwtUtils.parseToken(token, Kind.LOGIN));
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        SecretKey otherKey = Jwts.SIG.HS256.key().build();
        String token = Jwts.builder().claims(claims(JwtUtils.generateToken(user()))).signWith(otherKey).compact();

        assertThrows(JwtException.class, () -> JwtUtils.parseToken(token, Kind.LOGIN));
    }

    @Test
    void rejectsTextThatIsNotAToken() {
        for (String text : new String[]{"", " ", "7", "a.b.c"}) {
            assertThrows(JwtException.class, () -> JwtUtils.parseToken(text, Kind.LOGIN), text);
        }
    }

    @Test
    void refusesAMissingOrShortKey() {
        assertThrows(IllegalStateException.class, () -> JwtUtils.loadKey(null));
        assertThrows(IllegalStateException.class, () -> JwtUtils.loadKey("a".repeat(31)));
    }
}
