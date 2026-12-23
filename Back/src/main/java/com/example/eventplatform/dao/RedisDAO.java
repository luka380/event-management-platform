package com.example.eventplatform.dao;

import com.example.eventplatform.model.dto.EventStatsDTO;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.exceptions.JedisException;

import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Caches the view and reaction counts, which are read far more often than they change. The database holds the
 * truth: entries are dropped after a change is committed, and everything still works while Redis is down.
 */
@ApplicationScoped
public class RedisDAO {
    private static final Logger LOG = Logger.getLogger(RedisDAO.class.getName());
    private static final String STATS = "event-platform:stats:";
    private static final String RANKINGS = "event-platform:rankings";
    private static final Duration STATS_TTL = Duration.ofMinutes(10);
    /** Rankings are dropped on every view, so this only matters for the 30-day window moving on. */
    private static final Duration RANKINGS_TTL = Duration.ofMinutes(1);

    @Inject
    UnifiedJedis redis;

    /** Fired inside the transaction that changed an event, its views or its reactions. */
    public record EventChanged(Long eventId) {
    }

    public EventStatsDTO getStats(Long eventId, Supplier<EventStatsDTO> fromDatabase) {
        String key = STATS + eventId;
        String cached = read(() -> redis.get(key));
        if (cached != null) {
            String[] counts = cached.split(",");
            return new EventStatsDTO(Long.parseLong(counts[0]), Long.parseLong(counts[1]), Long.parseLong(counts[2]));
        }
        EventStatsDTO stats = fromDatabase.get();
        write(() -> redis.setex(key, STATS_TTL.toSeconds(), stats.views() + "," + stats.likes() + ","
                + stats.dislikes()));
        return stats;
    }

    /** @param name identifies the ranking, including its length and period */
    public Map<Long, Long> getRanking(String name, Supplier<Map<Long, Long>> fromDatabase) {
        String cached = read(() -> redis.hget(RANKINGS, name));
        if (cached != null) {
            return parseRanking(cached);
        }
        Map<Long, Long> ranking = fromDatabase.get();
        write(() -> {
            redis.hset(RANKINGS, name, ranking.entrySet().stream()
                    .map(entry -> entry.getKey() + ":" + entry.getValue())
                    .collect(Collectors.joining(",")));
            redis.expire(RANKINGS, RANKINGS_TTL.toSeconds());
        });
        return ranking;
    }

    void dropOutdated(@Observes(during = TransactionPhase.AFTER_SUCCESS) EventChanged change) {
        write(() -> redis.del(STATS + change.eventId(), RANKINGS));
    }

    private static Map<Long, Long> parseRanking(String cached) {
        Map<Long, Long> ranking = new LinkedHashMap<>();
        Arrays.stream(cached.split(",")).filter(entry -> !entry.isEmpty()).map(entry -> entry.split(":"))
                .forEach(entry -> ranking.put(Long.valueOf(entry[0]), Long.valueOf(entry[1])));
        return ranking;
    }

    private static String read(Supplier<String> command) {
        try {
            return command.get();
        } catch (JedisException e) {
            LOG.warning("Reading from the cache failed: " + e.getMessage());
            return null;
        }
    }

    private static void write(Runnable command) {
        try {
            command.run();
        } catch (JedisException e) {
            LOG.warning("Writing to the cache failed: " + e.getMessage());
        }
    }
}
