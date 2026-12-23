package com.example.eventplatform.security;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.model.entity.BaseUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.NewCookie;

import java.time.Duration;

/** Builds the cookies. They hold only the token: WildFly quotes a value that has a space in it. */
@ApplicationScoped
public class Cookies {
    public static final String LOGIN = "login";
    public static final String VISITOR = "visitor";
    private static final String PATH = "/api";

    @Inject
    AppConfig config;

    public NewCookie login(BaseUser user) {
        return cookie(LOGIN, JwtUtils.generateToken(user), JwtUtils.TOKEN_LIFETIME);
    }

    public NewCookie visitor(BaseUser visitor) {
        return cookie(VISITOR, JwtUtils.generateToken(visitor), JwtUtils.VISITOR_LIFETIME);
    }

    public NewCookie removed(String name) {
        return cookie(name, "", Duration.ZERO);
    }

    private NewCookie cookie(String name, String value, Duration maxAge) {
        return new NewCookie.Builder(name)
                .value(value)
                .path(PATH)
                .maxAge((int) maxAge.toSeconds())
                .httpOnly(true)
                .secure(config.isCookieSecure())
                // Other sites cannot make the browser send the cookie with a request that changes something.
                .sameSite(NewCookie.SameSite.LAX)
                .build();
    }
}
