package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.Comment;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
public class CommentDAO extends SimpleAbstractDAO<Comment, Long> {

    protected CommentDAO() {
        super(Comment.class);
    }

    public List<Comment> findByEventId(Long eventId) {
        return em.createQuery("SELECT c FROM Comment c WHERE c.event.id = :eventId", Comment.class)
                .setParameter("eventId", eventId)
                .getResultList();
    }
}
