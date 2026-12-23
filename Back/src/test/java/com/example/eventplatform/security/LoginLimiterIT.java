package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import redis.clients.jedis.RedisClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the limiter against a real Redis, at moments that cannot be hit through the API. */
class LoginLimiterIT {
    private static final String EMAIL = "ana@example.com";
    private static final String ADDRESS = "192.0.2.1";
    private static final String ACCOUNT_KEY = "event-platform:login:account:" + EMAIL;
    private static final String ADDRESS_KEY = "event-platform:login:address:" + ADDRESS;

    private static final GenericContainer<?> CONTAINER = new GenericContainer<>("redis:8.2-alpine").withExposedPorts(6379);
    private static RedisClient redis;
    private final LoginLimiter limiter = new LoginLimiter();

    @BeforeAll
    static void start() {
        CONTAINER.start();
        redis = RedisClient.create(CONTAINER.getHost(), CONTAINER.getMappedPort(6379));
    }

    @AfterAll
    static void stop() {
        redis.close();
        CONTAINER.stop();
    }

    @BeforeEach
    void reset() {
        redis.del(ACCOUNT_KEY, ADDRESS_KEY);
        limiter.redis = redis;
    }

    @Test
    void aCounterThatExpiresDuringALoginIsNotRecreated() {
        limiter.countAttempt(EMAIL, ADDRESS);
        redis.del(ACCOUNT_KEY, ADDRESS_KEY);

        limiter.loginSucceeded(EMAIL, ADDRESS);

        assertFalse(redis.exists(ADDRESS_KEY));
        assertFalse(redis.exists(ACCOUNT_KEY));
    }

    @Test
    void aCounterWithoutExpiryGetsOne() {
        redis.set(ADDRESS_KEY, "31");
        redis.set(ACCOUNT_KEY, "31");

        assertThrows(ApiException.class, () -> limiter.countAttempt(EMAIL, ADDRESS));
        redis.del(ACCOUNT_KEY);
        assertThrows(ApiException.class, () -> limiter.countAttempt(EMAIL, ADDRESS));

        assertTrue(redis.ttl(ADDRESS_KEY) > 0 && redis.ttl(ACCOUNT_KEY) > 0);
    }

    @Test
    void furtherAttemptsDoNotExtendTheWait() {
        limiter.countAttempt(EMAIL, ADDRESS);
        redis.expire(ADDRESS_KEY, 100);
        limiter.countAttempt(EMAIL, ADDRESS);

        assertTrue(redis.ttl(ADDRESS_KEY) <= 100);
        limiter.loginSucceeded(EMAIL, ADDRESS);
        assertEquals("1", redis.get(ADDRESS_KEY));
        assertTrue(redis.ttl(ADDRESS_KEY) > 0);
    }
}
