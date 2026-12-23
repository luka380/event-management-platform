package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.exceptions.JedisConnectionException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The limit itself is tested against a real Redis in AuthIT and LoginLimiterIT. */
class LoginLimiterTest {
    private final UnifiedJedis redis = mock(UnifiedJedis.class);
    private final LoginLimiter limiter = new LoginLimiter();

    @BeforeEach
    void injectRedis() {
        limiter.redis = redis;
    }

    @Test
    void nobodyLogsInWhileAttemptsCannotBeCounted() {
        when(redis.eval(anyString(), anyList(), anyList())).thenThrow(new JedisConnectionException("down"));

        var refused = assertThrows(ApiException.class, () -> limiter.countAttempt("ana@example.com", "192.0.2.1"));

        assertEquals(ErrorCode.UNAVAILABLE, refused.getCode());
    }

    @Test
    void theAddressIsLimitedEvenWhenEveryAttemptNamesAnotherAccount() {
        List<String> addressKey = List.of("event-platform:login:address:192.0.2.1");
        when(redis.eval(anyString(), eq(List.of("event-platform:login:account:ana@example.com")), anyList())).thenReturn(1L);
        when(redis.eval(anyString(), eq(addressKey), anyList())).thenReturn((long) LoginLimiter.MAX_PER_ADDRESS);
        assertDoesNotThrow(() -> limiter.countAttempt("ana@example.com", "192.0.2.1"));

        when(redis.eval(anyString(), eq(addressKey), anyList())).thenReturn(LoginLimiter.MAX_PER_ADDRESS + 1L);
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
