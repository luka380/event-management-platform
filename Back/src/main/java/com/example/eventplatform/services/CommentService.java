package com.example.eventplatform.services;

import com.example.eventplatform.dao.CommentDAO;
import com.example.eventplatform.dao.UserCommentTrackingDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.CommentDTO;
import com.example.eventplatform.model.dto.CommentRequestDTO;
import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.model.dto.ReactionCountDTO;
import com.example.eventplatform.model.entity.Comment;
import com.example.eventplatform.model.entity.CommentAuthor;
import com.example.eventplatform.model.entity.Event;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.security.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@ApplicationScoped
@Transactional
public class CommentService {
    @Inject
    CommentDAO commentDAO;
    @Inject
    UserCommentTrackingDAO trackingDAO;
    @Inject
    EventAccess access;
    @Inject
    CurrentUser currentUser;

    public PageDTO<CommentDTO> getComments(Long eventId, int page, int size) {
        access.find(eventId);
        List<Comment> comments = commentDAO.findByEvent(eventId, page, size);
        Map<Long, ReactionCountDTO> reactions =
                trackingDAO.getReactions(comments.stream().map(Comment::getId).toList(), currentUser.getId());
        return new PageDTO<>(comments.stream()
                .map(comment -> CommentDTO.fromEntity(comment,
                        reactions.getOrDefault(comment.getId(), ReactionCountDTO.NONE)))
                .toList(), commentDAO.countByEvent(eventId), page, size);
    }

    public CommentDTO addComment(Long eventId, CommentRequestDTO request) {
        Event event = access.find(eventId);
        Comment comment = new Comment();
        comment.setEvent(event);
        comment.setAuthorType(CommentAuthor.of(currentUser.getRegistered(), event));
        comment.setAuthor(authorName(request));
        comment.setContent(request.text().strip());
        comment.setCreatedAt(Instant.now());
        return CommentDTO.fromEntity(commentDAO.insert(comment), ReactionCountDTO.NONE);
    }

    /** For whoever manages the event, so that they can remove abuse. */
    public void deleteComment(Long commentId) {
        Comment comment = commentDAO.findById(commentId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        access.requireManager(comment.getEvent());
        commentDAO.delete(comment);
    }

    private String authorName(CommentRequestDTO request) {
        RegisteredUser user = currentUser.getRegistered();
        if (user != null) {
            return user.getFullName();
        }
        if (request.authorName() == null || request.authorName().isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, Map.of("authorName", "must not be blank"));
        }
        return request.authorName().strip();
    }
}
