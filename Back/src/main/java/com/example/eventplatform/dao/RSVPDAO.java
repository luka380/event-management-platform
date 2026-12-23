package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.RSVP;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class RSVPDAO extends SimpleAbstractDAO<RSVP, RSVP.CombinedKey> {
    public RSVPDAO() {
        super(RSVP.class);
    }

    public long countByEvent(Long eventId) {
        return em.createQuery("SELECT COUNT(r) FROM RSVP r WHERE r.combinedKey.eventId = :eventId", Long.class)
                .setParameter("eventId", eventId)
                .getSingleResult();
    }

    /** In the order people signed up. */
    public List<RSVP> findByEvent(Long eventId, int page, int size) {
        return page(em.createQuery("SELECT r FROM RSVP r WHERE r.combinedKey.eventId = :eventId "
                + "ORDER BY r.createdAt, r.combinedKey.email", RSVP.class).setParameter("eventId", eventId), page, size);
    }
}
