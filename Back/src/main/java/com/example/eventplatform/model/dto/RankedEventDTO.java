package com.example.eventplatform.model.dto;

/** An event in a ranking, with the number it was ranked by. */
public record RankedEventDTO(EventDTO event, long count) {
}
