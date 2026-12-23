package com.example.eventplatform.dao;

import com.example.eventplatform.model.dto.ReactionCountDTO;
import com.example.eventplatform.model.entity.UserCommentTracking;
import com.example.eventplatform.model.entity.UserReaction;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class UserCommentTrackingDAO extends SimpleAbstractDAO<UserCommentTracking, UserCommentTracking.CombinedKey> {
    public UserCommentTrackingDAO() {
        super(UserCommentTracking.class);
    }

    public void setReaction(Long commentId, Long userId, UserReaction reaction) {
        em.createNativeQuery("INSERT INTO usercommenttracking (comment_id, user_id, reaction) "
                        + "VALUES (:commentId, :userId, :reaction) "
                        + "ON CONFLICT (comment_id, user_id) DO UPDATE SET reaction = excluded.reaction")
                .setParameter("commentId", commentId)
                .setParameter("userId", userId)
                .setParameter("reaction", reaction.name())
                .executeUpdate();
    }

    /**
     * Counts the reactions of several comments with one query. Comments without any are missing from the result.
     *
     * @param userId whose own reaction to report, or null for a visitor who has none yet
     */
    public Map<Long, ReactionCountDTO> getReactions(List<Long> commentIds, Long userId) {
        Map<Long, ReactionCountDTO> counts = new HashMap<>();
        if (commentIds.isEmpty()) {
            return counts;
        }
        List<Object[]> rows = em.createQuery("SELECT t.combinedKey.commentId, "
                        + "SUM(CASE WHEN t.reaction = LIKE THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN t.reaction = DISLIKE THEN 1 ELSE 0 END), "
                        + "MAX(CASE WHEN t.combinedKey.userId = :userId THEN CAST(t.reaction AS String) END) "
                        + "FROM UserCommentTracking t WHERE t.combinedKey.commentId IN :ids "
                        + "GROUP BY t.combinedKey.commentId", Object[].class)
                .setParameter("ids", commentIds)
                .setParameter("userId", userId == null ? -1L : userId)
                .getResultList();
        for (Object[] row : rows) {
            UserReaction own = row[3] == null ? UserReaction.NO_ACTION : UserReaction.valueOf((String) row[3]);
            counts.put((Long) row[0], new ReactionCountDTO((Long) row[1], (Long) row[2], own));
        }
        return counts;
    }
}
