package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.RSVP;

import java.time.Instant;

public record RsvpDTO(String email, Instant createdAt) {
    public static RsvpDTO fromEntity(RSVP rsvp) {
        return new RsvpDTO(rsvp.getCombinedKey().getEmail(), rsvp.getCreatedAt());
    }
}
