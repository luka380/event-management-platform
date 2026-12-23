package com.example.eventplatform.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 5000)
    private String description;

    @Column(nullable = false)
    private Instant createdAt;

    /** Local time at the venue, in the time zone set by EVENT_TIME_ZONE. */
    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Column(nullable = false)
    private String location;

    /** How many people can sign up, or null when the event does not take sign-ups. */
    private Integer maxOccupants;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private RegisteredUser author;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Category category;

    @ElementCollection
    @CollectionTable(name = "event_tag", joinColumns = @JoinColumn(name = "event_id", nullable = false))
    @Column(name = "tag", nullable = false, length = 128)
    private Set<String> tags = new HashSet<>();
}
