package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.Comment;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class CommentDAO extends SimpleAbstractDAO<Comment, Long> {
    public CommentDAO() {
        super(Comment.class);
    }

    /** Newest first. */
    public List<Comment> findByEvent(Long eventId, int page, int size) {
        return page(em.createQuery("SELECT c FROM Comment c WHERE c.event.id = :eventId ORDER BY c.id DESC",
                Comment.class).setParameter("eventId", eventId), page, size);
    }

    public long countByEvent(Long eventId) {
        return em.createQuery("SELECT COUNT(c) FROM Comment c WHERE c.event.id = :eventId", Long.class)
                .setParameter("eventId", eventId)
                .getSingleResult();
    }
}
