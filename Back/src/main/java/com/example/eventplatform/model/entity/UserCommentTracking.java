package com.example.eventplatform.model.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One row per visitor and comment they reacted to. */
@Getter
@NoArgsConstructor
@Entity
public class UserCommentTracking {
    @EmbeddedId
    private CombinedKey combinedKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("commentId")
    private Comment comment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")
    private BaseUser user;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private UserReaction reaction;


    @EqualsAndHashCode
    @NoArgsConstructor
    @Embeddable
    public static class CombinedKey {
        private Long userId;
        private Long commentId;

        public CombinedKey(Long userId, Long commentId) {
            this.userId = userId;
            this.commentId = commentId;
        }
    }
}
