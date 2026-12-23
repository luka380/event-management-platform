package com.example.eventplatform.model.dto;

public record CommentStats(Long commentId, Long likes, Long dislikes, boolean isLiked, boolean isDisliked) {
}
