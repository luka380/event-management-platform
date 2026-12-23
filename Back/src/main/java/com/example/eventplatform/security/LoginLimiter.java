package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.entity.RegisteredUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.exceptions.JedisException;

import java.time.Duration;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Limits failed logins per account and per address. Attempts are counted before the password is checked, so
 * sending many at once does not get around the limit. When Redis is down nobody can log in, because the
 * alternative is unlimited guessing.
 */
@ApplicationScoped
public class LoginLimiter {
    static final int MAX_PER_ACCOUNT = 5;
    static final int MAX_PER_ADDRESS = 30;
    static final Duration WINDOW = Duration.ofMinutes(15);

    /** Counts up. Also starts the window, in the same step, so that no counter can stay without an end. */
    private static final String COUNT_UP = """
            local count = redis.call('INCR', KEYS[1])
            if redis.call('TTL', KEYS[1]) < 0 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return count
            """;
    /** Counts down, but only while the counter exists. It may have expired since the attempt was counted. */
    private static final String COUNT_DOWN = "if redis.call('EXISTS', KEYS[1]) == 1 then redis.call('DECR', KEYS[1]) end";

    private static final Logger LOG = Logger.getLogger(LoginLimiter.class.getName());

    @Inject
    UnifiedJedis redis;

    public void countAttempt(String email, String address) {
        try {
            count(accountKey(email), MAX_PER_ACCOUNT);
            count(addressKey(address), MAX_PER_ADDRESS);
        } catch (JedisException e) {
            LOG.log(Level.SEVERE, "Login refused, Redis is not available", e);
            throw new ApiException(ErrorCode.UNAVAILABLE);
        }
    }

    /** A successful login does not count against the account or the address. */
    public void loginSucceeded(String email, String address) {
        try {
            redis.del(accountKey(email));
            redis.eval(COUNT_DOWN, List.of(addressKey(address)), List.of());
        } catch (JedisException e) {
            LOG.log(Level.WARNING, "Could not reset the login limit", e);
        }
    }

    private void count(String key, int max) {
        long attempts = (Long) redis.eval(COUNT_UP, List.of(key), List.of(Long.toString(WINDOW.toSeconds())));
        if (attempts > max) {
            throw ApiException.tooManyAttempts(Math.max(1, redis.ttl(key)));
        }
    }

    private static String accountKey(String email) {
        return "event-platform:login:account:" + RegisteredUser.normalizeEmail(email);
    }

    private static String addressKey(String address) {
        return "event-platform:login:address:" + address;
    }
}
