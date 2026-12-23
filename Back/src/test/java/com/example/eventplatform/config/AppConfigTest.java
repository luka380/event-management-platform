package com.example.eventplatform.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {
    private final Map<String, String> env = new HashMap<>(Map.of(
            "JWT_SECRET", "x".repeat(32), "REDIS_HOST", "redis", "REDIS_PASSWORD", "x"));
    private final AppConfig config = new AppConfig(env);

    @Test
    void onlyOptionalSettingsHaveDefaults() {
        assertDoesNotThrow(config::validate);
        assertEquals(6379, config.getRedisPort());
        assertEquals(ZoneId.of("Europe/Belgrade"), config.getEventTimeZone());
        assertTrue(config.isCookieSecure());
        assertFalse(config.isDemoData());
    }

    @ParameterizedTest
    @ValueSource(strings = {"JWT_SECRET", "REDIS_HOST", "REDIS_PASSWORD"})
    void aMissingOrEmptyRequiredSettingStopsTheStart(String name) {
        env.put(name, " ");
        assertTrue(assertThrows(IllegalStateException.class, config::validate).getMessage().startsWith(name));
        env.remove(name);
        assertThrows(IllegalStateException.class, config::validate);
    }

    @ParameterizedTest
    @CsvSource({"JWT_SECRET,too-short", "REDIS_PORT,abc", "COOKIE_SECURE,yes", "DEMO_DATA,1", "EVENT_TIME_ZONE,Mars/Base"})
    void aWrongValueStopsTheStart(String name, String value) {
        env.put(name, value);
        assertTrue(assertThrows(IllegalStateException.class, config::validate).getMessage().startsWith(name));
    }

    @Test
    void demoDataNeedsAPassword() {
        env.put("DEMO_DATA", "true");
        assertThrows(IllegalStateException.class, config::validate);
        env.put("DEMO_PASSWORD", "something");
        assertDoesNotThrow(config::validate);
    }
}
