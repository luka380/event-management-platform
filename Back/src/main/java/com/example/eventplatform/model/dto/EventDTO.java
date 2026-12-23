package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.Event;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public record EventDTO(Long id, String title, String description, Instant createdAt, LocalDateTime startsAt,
                       String location, Integer maxCapacity, AuthorDTO author, CategoryDTO category,
                       List<String> tags) {

    public static EventDTO fromEntity(Event event) {
        return new EventDTO(event.getId(), event.getTitle(), event.getDescription(), event.getCreatedAt(),
                event.getStartsAt(), event.getLocation(), event.getMaxOccupants(),
                AuthorDTO.fromEntity(event.getAuthor()), CategoryDTO.fromEntity(event.getCategory()),
                event.getTags().stream().sorted().toList());
    }
}
