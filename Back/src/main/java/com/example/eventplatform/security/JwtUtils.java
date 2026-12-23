package com.example.eventplatform.security;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/** Signs and reads the two kinds of tokens: logins and the ids of anonymous visitors. */
public final class JwtUtils {
    /** How long a login lasts. The login cookie uses the same value. */
    public static final Duration TOKEN_LIFETIME = Duration.ofDays(1);
    /** How long a visitor is recognised, which keeps views and reactions at one per visitor. */
    public static final Duration VISITOR_LIFETIME = Duration.ofDays(365);

    private static final int MIN_SECRET_BYTES = 32;
    private static final String KIND = "kind";
    private static final String VERSION = "version";
    private static final byte[] KEY = loadKey(System.getenv(AppConfig.JWT_SECRET));

    public enum Kind {LOGIN, VISITOR}

    public record Token(Kind kind, long userId, int version) {
    }

    private JwtUtils() {
    }

    /** @throws IllegalStateException when the secret is missing or too short to be safe */
    public static byte[] loadKey(String secret) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(AppConfig.JWT_SECRET + " must be set to at least " + MIN_SECRET_BYTES
                    + " characters, see README.md");
        }
        return bytes;
    }

    public static String generateToken(BaseUser user) {
        return generateToken(user, Instant.now());
    }

    static String generateToken(BaseUser user, Instant issuedAt) {
        boolean login = user instanceof RegisteredUser;
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(Long.toString(user.getId()))
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(issuedAt.plus(login ? TOKEN_LIFETIME : VISITOR_LIFETIME)))
                .claim(KIND, (login ? Kind.LOGIN : Kind.VISITOR).name())
                .claim(VERSION, login ? ((RegisteredUser) user).getTokenVersion() : 0)
                .build();
        return sign(claims, KEY);
    }

    static String sign(JWTClaimsSet claims, byte[] key) {
        try {
            SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            token.sign(new MACSigner(key));
            return token.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("The token could not be signed", e);
        }
    }

    /** Empty when the token is expired, malformed, not signed with our key or of the other kind. */
    public static Optional<Token> parseToken(String token, Kind expected) {
        try {
            SignedJWT signed = SignedJWT.parse(token);
            // Nothing in the token is read before its signature was checked, and only with the algorithm used above.
            if (!JWSAlgorithm.HS256.equals(signed.getHeader().getAlgorithm()) || !signed.verify(new MACVerifier(KEY))) {
                return Optional.empty();
            }
            JWTClaimsSet claims = signed.getJWTClaimsSet();
            Date expiry = claims.getExpirationTime();
            if (expiry == null || !expiry.after(new Date()) || !expected.name().equals(claims.getStringClaim(KIND))) {
                return Optional.empty();
            }
            return Optional.of(new Token(expected, Long.parseLong(claims.getSubject()), claims.getIntegerClaim(VERSION)));
        } catch (ParseException | JOSEException e) {
            return Optional.empty();
        }
    }
}
