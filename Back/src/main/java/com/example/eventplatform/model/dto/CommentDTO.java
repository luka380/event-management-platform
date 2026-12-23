package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.Comment;
import com.example.eventplatform.model.entity.CommentAuthor;
import com.example.eventplatform.model.entity.UserReaction;

import java.time.Instant;

public record CommentDTO(Long id, String authorName, CommentAuthor authorType, String text, Instant createdAt, long likes,
                         long dislikes, UserReaction myReaction) {

    public static CommentDTO fromEntity(Comment comment, ReactionCountDTO reactions) {
        return new CommentDTO(comment.getId(), comment.getAuthor(), comment.getAuthorType(), comment.getContent(),
                comment.getCreatedAt(), reactions.likes(), reactions.dislikes(), reactions.myReaction());
    }
}
