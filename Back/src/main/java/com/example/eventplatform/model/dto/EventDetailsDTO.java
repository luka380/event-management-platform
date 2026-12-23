package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.UserReaction;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Everything the event page shows apart from comments. */
public record EventDetailsDTO(@JsonUnwrapped EventDTO event, EventStatsDTO stats, long signUps, boolean started,
                              UserReaction myReaction) {
}
