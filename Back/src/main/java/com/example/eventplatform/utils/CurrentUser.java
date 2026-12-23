package com.example.eventplatform.utils;

import com.example.eventplatform.model.dto.UserDTO;
import jakarta.enterprise.context.RequestScoped;

@RequestScoped
public class CurrentUser {
    private UserDTO user;

    public UserDTO get() {
        return user;
    }

    public void set(UserDTO user) {
        this.user = user;
    }
}
