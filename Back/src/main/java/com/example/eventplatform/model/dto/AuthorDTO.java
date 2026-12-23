package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.RegisteredUser;

/** The public part of an account. The email address is left out on purpose. */
public record AuthorDTO(Long id, String firstName, String lastName) {
    public static AuthorDTO fromEntity(RegisteredUser user) {
        return new AuthorDTO(user.getId(), user.getFirstname(), user.getLastname());
    }
}
