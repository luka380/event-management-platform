package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.UserReaction;
import jakarta.validation.constraints.NotNull;

public record ReactionDTO(@NotNull UserReaction reaction) {
}
