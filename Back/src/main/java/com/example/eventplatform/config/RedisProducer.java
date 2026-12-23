package com.example.eventplatform.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.UnifiedJedis;

/** The pooled Redis connection. The application only touches keys that start with "event-platform:". */
@ApplicationScoped
public class RedisProducer {
    private static final int TIMEOUT_MILLIS = 2000;

    @Produces
    @Singleton
    public UnifiedJedis connect(AppConfig config) {
        ConnectionPoolConfig pool = new ConnectionPoolConfig();
        // Otherwise the first requests after a restart of Redis get connections that no longer work.
        pool.setTestOnBorrow(true);
        return RedisClient.builder()
                .poolConfig(pool)
                .hostAndPort(new HostAndPort(config.getRedisHost(), config.getRedisPort()))
                .clientConfig(DefaultJedisClientConfig.builder()
                        .password(config.getRedisPassword())
                        .connectionTimeoutMillis(TIMEOUT_MILLIS)
                        .socketTimeoutMillis(TIMEOUT_MILLIS)
                        .clientName("event-platform")
                        .build())
                .build();
    }

    public void close(@Disposes UnifiedJedis redis) {
        redis.close();
    }
}
