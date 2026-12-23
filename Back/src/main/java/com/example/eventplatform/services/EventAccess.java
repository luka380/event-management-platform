package com.example.eventplatform.services;

import com.example.eventplatform.dao.EventDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.entity.Event;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.security.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Finds events and decides who may manage them. */
@ApplicationScoped
public class EventAccess {
    @Inject
    EventDAO eventDAO;
    @Inject
    CurrentUser currentUser;

    public Event find(Long id) {
        return eventDAO.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    public Event findAndLock(Long id) {
        return eventDAO.findAndLock(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    /** Administrators manage every event, event creators only their own. */
    public Event requireManager(Event event) {
        RegisteredUser user = currentUser.requireRegistered();
        if (!user.isAdmin() && !user.getId().equals(event.getAuthor().getId())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        return event;
    }
}
