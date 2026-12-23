package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.exceptions.JedisConnectionException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The limit itself is tested against a real Redis in AuthIT. */
class LoginLimiterTest {
    private final UnifiedJedis redis = mock(UnifiedJedis.class);
    private final LoginLimiter limiter = new LoginLimiter();

    @BeforeEach
    void injectRedis() {
        limiter.redis = redis;
    }

    @Test
    void nobodyLogsInWhileAttemptsCannotBeCounted() {
        when(redis.incr(anyString())).thenThrow(new JedisConnectionException("down"));

        var refused = assertThrows(ApiException.class, () -> limiter.countAttempt("ana@example.com", "192.0.2.1"));

        assertEquals(ErrorCode.UNAVAILABLE, refused.getCode());
    }

    @Test
    void theAddressIsLimitedEvenWhenEveryAttemptNamesAnotherAccount() {
        when(redis.incr("event-platform:login:account:ana@example.com")).thenReturn(1L);
        when(redis.incr("event-platform:login:address:192.0.2.1")).thenReturn((long) LoginLimiter.MAX_PER_ADDRESS);
        assertDoesNotThrow(() -> limiter.countAttempt("ana@example.com", "192.0.2.1"));

        when(redis.incr("event-platform:login:address:192.0.2.1")).thenReturn(LoginLimiter.MAX_PER_ADDRESS + 1L);
        when(redis.ttl(anyString())).thenReturn(600L);
        var refused = assertThrows(ApiException.class, () -> limiter.countAttempt("ana@example.com", "192.0.2.1"));

        assertEquals(ErrorCode.TOO_MANY_ATTEMPTS, refused.getCode());
        assertEquals("600", refused.toResponse().getHeaderString("Retry-After"));
    }

    @Test
    void aFailingResetDoesNotUndoTheLogin() {
        when(redis.del(anyString())).thenThrow(new JedisConnectionException("down"));

        assertDoesNotThrow(() -> limiter.loginSucceeded("ana@example.com", "192.0.2.1"));
    }
}
