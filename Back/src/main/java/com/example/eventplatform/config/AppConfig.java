package com.example.eventplatform.config;

import com.example.eventplatform.security.JwtUtils;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Map;

/** Settings from the environment. The database settings are read by WildFly, see docker/configure.cli. */
@ApplicationScoped
public class AppConfig {
    public static final String JWT_SECRET = "JWT_SECRET";

    private final Map<String, String> env;

    public AppConfig() {
        this(System.getenv());
    }

    public AppConfig(Map<String, String> env) {
        this.env = env;
    }

    /** Reads every setting once, so that a missing or wrong one stops the start and not a later request. */
    public void validate() {
        JwtUtils.loadKey(required(JWT_SECRET));
        getRedisHost();
        getRedisPort();
        getRedisPassword();
        isCookieSecure();
        getEventTimeZone();
        if (isDemoData()) {
            getDemoPassword();
        }
    }

    public String getRedisHost() {
        return required("REDIS_HOST");
    }

    public int getRedisPort() {
        String port = optional("REDIS_PORT", "6379");
        try {
            return Integer.parseInt(port);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("REDIS_PORT is not a number: " + port);
        }
    }

    public String getRedisPassword() {
        return required("REDIS_PASSWORD");
    }

    public String getAdminEmail() {
        return required("ADMIN_EMAIL");
    }

    public String getAdminPassword() {
        return required("ADMIN_PASSWORD");
    }

    public boolean isDemoData() {
        return flag("DEMO_DATA", false);
    }

    public String getDemoPassword() {
        return required("DEMO_PASSWORD");
    }

    /** Off only for plain HTTP, where browsers would drop the cookie. */
    public boolean isCookieSecure() {
        return flag("COOKIE_SECURE", true);
    }

    /** The time zone in which event start times are given. */
    public ZoneId getEventTimeZone() {
        String zone = optional("EVENT_TIME_ZONE", "Europe/Belgrade");
        try {
            return ZoneId.of(zone);
        } catch (DateTimeException e) {
            throw new IllegalStateException("EVENT_TIME_ZONE is not a time zone: " + zone);
        }
    }

    private boolean flag(String name, boolean defaultValue) {
        String value = optional(name, Boolean.toString(defaultValue));
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalStateException(name + " must be true or false");
        };
    }

    private String required(String name) {
        String value = env.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is not set, see README.md");
        }
        return value;
    }

    private String optional(String name, String defaultValue) {
        String value = env.get(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
