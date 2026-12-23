package com.example.eventplatform.dao;

import com.example.eventplatform.model.dto.EventStatsDTO;
import com.example.eventplatform.model.entity.UserEventTracking;
import com.example.eventplatform.model.entity.UserReaction;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Views and reactions. Both are written with a single statement, so repeated clicks cannot collide. */
@ApplicationScoped
public class UserEventTrackingDAO extends SimpleAbstractDAO<UserEventTracking, UserEventTracking.CombinedKey> {
    public UserEventTrackingDAO() {
        super(UserEventTracking.class);
    }

    /** @return false when this visitor had already seen the event */
    public boolean addView(Long eventId, Long userId) {
        return em.createNativeQuery("INSERT INTO usereventtracking (event_id, user_id, reaction, viewedat) "
                        + "VALUES (:eventId, :userId, 'NO_ACTION', now()) ON CONFLICT DO NOTHING")
                .setParameter("eventId", eventId)
                .setParameter("userId", userId)
                .executeUpdate() > 0;
    }

    public void setReaction(Long eventId, Long userId, UserReaction reaction) {
        em.createNativeQuery("INSERT INTO usereventtracking (event_id, user_id, reaction, viewedat) "
                        + "VALUES (:eventId, :userId, :reaction, now()) "
                        + "ON CONFLICT (event_id, user_id) DO UPDATE SET reaction = excluded.reaction")
                .setParameter("eventId", eventId)
                .setParameter("userId", userId)
                .setParameter("reaction", reaction.name())
                .executeUpdate();
    }

    public UserReaction getReaction(Long eventId, Long userId) {
        return findById(new UserEventTracking.CombinedKey(userId, eventId))
                .map(UserEventTracking::getReaction)
                .orElse(UserReaction.NO_ACTION);
    }

    public EventStatsDTO getStats(Long eventId) {
        return em.createQuery("SELECT new com.example.eventplatform.model.dto.EventStatsDTO(COUNT(t), "
                        + "COALESCE(SUM(CASE WHEN t.reaction = LIKE THEN 1 ELSE 0 END), 0), "
                        + "COALESCE(SUM(CASE WHEN t.reaction = DISLIKE THEN 1 ELSE 0 END), 0)) "
                        + "FROM UserEventTracking t WHERE t.combinedKey.eventId = :eventId", EventStatsDTO.class)
                .setParameter("eventId", eventId)
                .getSingleResult();
    }

    /** Event ids with their number of views since the given time, the most viewed first. */
    public Map<Long, Long> getMostViewed(Instant since, int limit) {
        return ranking("WHERE t.viewedAt >= :value", since, limit);
    }

    /** Event ids with their number of likes and dislikes, the most first. */
    public Map<Long, Long> getMostReacted(int limit) {
        return ranking("WHERE t.reaction <> :value", UserReaction.NO_ACTION, limit);
    }

    private Map<Long, Long> ranking(String where, Object value, int limit) {
        List<Object[]> rows = em.createQuery("SELECT t.combinedKey.eventId, COUNT(t) FROM UserEventTracking t "
                        + where + " GROUP BY t.combinedKey.eventId ORDER BY COUNT(t) DESC, t.combinedKey.eventId DESC",
                        Object[].class)
                .setParameter("value", value)
                .setMaxResults(limit)
                .getResultList();
        Map<Long, Long> ranking = new LinkedHashMap<>();
        rows.forEach(row -> ranking.put((Long) row[0], (Long) row[1]));
        return ranking;
    }
}
