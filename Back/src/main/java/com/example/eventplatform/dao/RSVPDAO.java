package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.RSVP;
import jakarta.ejb.Stateless;

@Stateless
public class RSVPDAO extends SimpleAbstractDAO<RSVP, RSVP.CombinedKey> {

    protected RSVPDAO() {
        super(RSVP.class);
    }

    public int getCount(Long eventId) {
        return em.createQuery("SELECT COUNT(r) FROM RSVP r WHERE r.combinedKey.eventId = :eventId", Long.class).setParameter("eventId", eventId).getSingleResult().intValue();
    }
}
