package com.example.eventplatform.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The author name is ignored for logged-in users: their own name is used. */
public record CommentRequestDTO(@Size(max = 100) String authorName, @NotBlank @Size(max = 2000) String text) {
}
