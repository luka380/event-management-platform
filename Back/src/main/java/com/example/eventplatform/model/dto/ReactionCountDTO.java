package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.UserReaction;

/** The state of a comment's reactions, including the caller's own. */
public record ReactionCountDTO(long likes, long dislikes, UserReaction myReaction) {
    public static final ReactionCountDTO NONE = new ReactionCountDTO(0, 0, UserReaction.NO_ACTION);
}
