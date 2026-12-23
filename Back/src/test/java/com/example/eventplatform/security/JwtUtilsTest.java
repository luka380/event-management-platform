package com.example.eventplatform.security;

import com.example.eventplatform.model.entity.AnonymousUser;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.security.JwtUtils.Kind;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilsTest {
    private static final byte[] KEY = JwtUtils.loadKey(System.getenv("JWT_SECRET"));
    private static final byte[] LONG_KEY = "another key ".repeat(6).getBytes(StandardCharsets.UTF_8);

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

    private static JWTClaimsSet claims(String token) throws ParseException {
        return SignedJWT.parse(token).getJWTClaimsSet();
    }

    private static Duration lifetime(BaseUser user) throws ParseException {
        JWTClaimsSet claims = claims(JwtUtils.generateToken(user));
        return Duration.between(claims.getIssueTime().toInstant(), claims.getExpirationTime().toInstant());
    }

    private static void assertRefused(String token, Kind expected) {
        assertEquals(Optional.empty(), JwtUtils.parseToken(token, expected), token);
    }

    @Test
    void loginExpiresAfterOneDayAndVisitorAfterOneYear() throws ParseException {
        assertEquals(Duration.ofDays(1), lifetime(user()));
        assertEquals(Duration.ofDays(365), lifetime(visitor()));
    }

    @Test
    void parsesItsOwnTokens() {
        assertEquals(Optional.of(new JwtUtils.Token(Kind.LOGIN, 7, 3)),
                JwtUtils.parseToken(JwtUtils.generateToken(user()), Kind.LOGIN));
        assertEquals(Optional.of(new JwtUtils.Token(Kind.VISITOR, 8, 0)),
                JwtUtils.parseToken(JwtUtils.generateToken(visitor()), Kind.VISITOR));
    }

    @Test
    void aVisitorTokenIsNotALogin() {
        assertRefused(JwtUtils.generateToken(visitor()), Kind.LOGIN);
        assertRefused(JwtUtils.generateToken(user()), Kind.VISITOR);
    }

    @Test
    void acceptsATokenJustBeforeItExpires() {
        Instant issuedAt = Instant.now().minus(JwtUtils.TOKEN_LIFETIME).plusSeconds(60);

        assertEquals(7, JwtUtils.parseToken(JwtUtils.generateToken(user(), issuedAt), Kind.LOGIN).orElseThrow().userId());
    }

    @Test
    void refusesAnExpiredToken() {
        Instant issuedAt = Instant.now().minus(JwtUtils.TOKEN_LIFETIME).minusSeconds(1);

        assertRefused(JwtUtils.generateToken(user(), issuedAt), Kind.LOGIN);
    }

    @Test
    void refusesATokenWithoutExpiry() throws ParseException {
        JWTClaimsSet claims = new JWTClaimsSet.Builder(claims(JwtUtils.generateToken(user()))).expirationTime((Date) null).build();

        assertRefused(JwtUtils.sign(claims, KEY), Kind.LOGIN);
    }

    @Test
    void refusesATokenThatWasNotSignedWithOurKeyAndAlgorithm() throws Exception {
        JWTClaimsSet claims = claims(JwtUtils.generateToken(user()));
        SignedJWT otherAlgorithm = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
        otherAlgorithm.sign(new MACSigner(LONG_KEY));

        assertRefused(JwtUtils.sign(claims, LONG_KEY), Kind.LOGIN);
        assertRefused(otherAlgorithm.serialize(), Kind.LOGIN);
        assertRefused(new PlainJWT(claims).serialize(), Kind.LOGIN);
    }

    @Test
    void refusesAChangedToken() {
        String[] own = JwtUtils.generateToken(user()).split("\\.");
        RegisteredUser other = user();
        other.setId(1L);
        String[] others = JwtUtils.generateToken(other).split("\\.");

        assertRefused(own[0] + "." + others[1] + "." + own[2], Kind.LOGIN);
        assertRefused(own[0] + "." + own[1] + ".", Kind.LOGIN);
    }

    @Test
    void refusesTextThatIsNotAToken() {
        for (String text : new String[]{"", " ", "7", "a.b.c", "....", "e30.e30.e30"}) {
            assertRefused(text, Kind.LOGIN);
        }
    }

    @Test
    void refusesAMissingOrShortKey() {
        assertThrows(IllegalStateException.class, () -> JwtUtils.loadKey(null));
        assertThrows(IllegalStateException.class, () -> JwtUtils.loadKey("a".repeat(31)));
    }
}
