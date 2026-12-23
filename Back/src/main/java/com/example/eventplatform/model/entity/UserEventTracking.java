package com.example.eventplatform.model.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
/** One row per visitor and event. The row itself counts as a view. */
@Getter
@NoArgsConstructor
@Entity
public class UserEventTracking {
    @EmbeddedId
    private CombinedKey combinedKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("eventId")
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")
    private BaseUser user;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private UserReaction reaction;

    @Column(nullable = false)
    private Instant viewedAt;

    @EqualsAndHashCode
    @NoArgsConstructor
    @Embeddable
    public static class CombinedKey {
        private Long userId;
        private Long eventId;

        public CombinedKey(Long userId, Long eventId) {
            this.userId = userId;
            this.eventId = eventId;
        }
    }
}
