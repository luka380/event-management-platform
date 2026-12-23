package com.example.eventplatform.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserLoginDTO(@NotBlank @Size(max = 255) String email, @NotBlank @Size(max = 1000) String password) {
}
