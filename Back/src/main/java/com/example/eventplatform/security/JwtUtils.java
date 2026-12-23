package com.example.eventplatform.security;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/** Signs and reads the two kinds of tokens: logins and the ids of anonymous visitors. */
public final class JwtUtils {
    /** How long a login lasts. The login cookie uses the same value. */
    public static final Duration TOKEN_LIFETIME = Duration.ofDays(1);
    /** How long a visitor is recognised, which keeps views and reactions at one per visitor. */
    public static final Duration VISITOR_LIFETIME = Duration.ofDays(365);

    private static final int MIN_SECRET_BYTES = 32;
    private static final String KIND = "kind";
    private static final String VERSION = "version";
    private static final SecretKey KEY = loadKey(System.getenv(AppConfig.JWT_SECRET));

    public enum Kind {LOGIN, VISITOR}

    public record Token(Kind kind, long userId, int version) {
    }

    private JwtUtils() {
    }

    /** @throws IllegalStateException when the secret is missing or too short to be safe */
    public static SecretKey loadKey(String secret) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(AppConfig.JWT_SECRET + " must be set to at least " + MIN_SECRET_BYTES
                    + " characters, see README.md");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public static String generateToken(BaseUser user) {
        return generateToken(user, Instant.now());
    }

    static String generateToken(BaseUser user, Instant issuedAt) {
        boolean login = user instanceof RegisteredUser;
        return Jwts.builder()
                .subject(Long.toString(user.getId()))
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plus(login ? TOKEN_LIFETIME : VISITOR_LIFETIME)))
                .claim(KIND, (login ? Kind.LOGIN : Kind.VISITOR).name())
                .claim(VERSION, login ? ((RegisteredUser) user).getTokenVersion() : 0)
                .signWith(KEY, Jwts.SIG.HS256)
                .compact();
    }

    /** @throws JwtException when the token is expired, malformed, not signed with our key or of the other kind */
    public static Token parseToken(String token, Kind expected) {
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(KEY).build().parseSignedClaims(token).getPayload();
        } catch (IllegalArgumentException e) {
            throw new UnsupportedJwtException("Token is empty", e);
        }
        // The parser rejects expired tokens, but accepts a token that has no expiry at all.
        if (claims.getExpiration() == null) {
            throw new UnsupportedJwtException("Token has no expiry");
        }
        if (!expected.name().equals(claims.get(KIND, String.class))) {
            throw new UnsupportedJwtException("Token is not a " + expected + " token");
        }
        return new Token(expected, Long.parseLong(claims.getSubject()), claims.get(VERSION, Integer.class));
    }
}
