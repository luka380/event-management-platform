package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.UserType;
import com.example.eventplatform.security.PasswordHasher;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Body for creating or changing an account. The password may be left out when changing one. */
public record UserRequestDTO(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotNull UserType userType,
        String password) {

    @JsonIgnore
    @AssertTrue(message = "must be ADMIN or EVENT_CREATOR")
    public boolean isUserTypeAssignable() {
        return userType != UserType.ANONYMOUS;
    }

    @JsonIgnore
    @AssertTrue(message = PasswordHasher.RULES)
    public boolean isPasswordAcceptable() {
        return password == null || PasswordHasher.isAcceptable(password);
    }
}
