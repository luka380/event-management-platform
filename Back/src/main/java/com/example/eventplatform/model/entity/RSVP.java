package com.example.eventplatform.model.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
public class RSVP {
    @EmbeddedId
    private CombinedKey combinedKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("eventId")
    private Event event;

    @Column(nullable = false)
    private Instant createdAt;

    public RSVP(Event event, String email, Instant createdAt) {
        this.combinedKey = new CombinedKey(email, event.getId());
        this.event = event;
        this.createdAt = createdAt;
    }

    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor
    @Embeddable
    public static class CombinedKey {
        private String email;
        private Long eventId;

        public CombinedKey(String email, Long eventId) {
            this.email = email;
            this.eventId = eventId;
        }
    }
}
