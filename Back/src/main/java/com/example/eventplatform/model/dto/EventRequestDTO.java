package com.example.eventplatform.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/** Body for creating or changing an event. Leave maxCapacity out for events that do not take sign-ups. */
public record EventRequestDTO(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 5000) String description,
        @NotNull LocalDateTime startsAt,
        @NotBlank @Size(max = 200) String location,
        @NotNull Long categoryId,
        @Min(1) @Max(1_000_000) Integer maxCapacity,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 50) String> tags) {

    @JsonIgnore
    @AssertTrue(message = "must be before the year 10000")
    public boolean isStartsAtAcceptable() {
        return startsAt == null || startsAt.getYear() < 10_000;
    }
}
