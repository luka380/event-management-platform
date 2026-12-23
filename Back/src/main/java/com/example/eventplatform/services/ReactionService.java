package com.example.eventplatform.services;

import com.example.eventplatform.dao.CommentDAO;
import com.example.eventplatform.dao.RedisDAO;
import com.example.eventplatform.dao.UserCommentTrackingDAO;
import com.example.eventplatform.dao.UserEventTrackingDAO;
import com.example.eventplatform.dao.UsersDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.EventStatsDTO;
import com.example.eventplatform.model.dto.ReactionCountDTO;
import com.example.eventplatform.model.entity.AnonymousUser;
import com.example.eventplatform.model.entity.UserReaction;
import com.example.eventplatform.security.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

/** Views, likes and dislikes. Each visitor counts once per event and once per comment. */
@ApplicationScoped
@Transactional
public class ReactionService {
    @Inject
    UserEventTrackingDAO eventTrackingDAO;
    @Inject
    UserCommentTrackingDAO commentTrackingDAO;
    @Inject
    CommentDAO commentDAO;
    @Inject
    UsersDAO usersDAO;
    @Inject
    EventAccess access;
    @Inject
    CurrentUser currentUser;
    @Inject
    Event<RedisDAO.EventChanged> changes;

    public void viewEvent(Long eventId) {
        access.find(eventId);
        if (eventTrackingDAO.addView(eventId, visitorId())) {
            changes.fire(new RedisDAO.EventChanged(eventId));
        }
    }

    public EventStatsDTO reactToEvent(Long eventId, UserReaction reaction) {
        access.find(eventId);
        eventTrackingDAO.setReaction(eventId, visitorId(), reaction);
        changes.fire(new RedisDAO.EventChanged(eventId));
        return eventTrackingDAO.getStats(eventId);
    }

    public ReactionCountDTO reactToComment(Long commentId, UserReaction reaction) {
        commentDAO.findById(commentId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Long visitorId = visitorId();
        commentTrackingDAO.setReaction(commentId, visitorId, reaction);
        return commentTrackingDAO.getReactions(List.of(commentId), visitorId).get(commentId);
    }

    /** Visitors are stored only when they do something that counts, not on every request. */
    private Long visitorId() {
        if (currentUser.getId() == null) {
            currentUser.setNewVisitor(usersDAO.insert(new AnonymousUser()));
        }
        return currentUser.getId();
    }
}
