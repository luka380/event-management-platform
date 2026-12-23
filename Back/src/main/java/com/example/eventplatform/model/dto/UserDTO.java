package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.model.entity.UserStatus;
import com.example.eventplatform.model.entity.UserType;

/** An account as administrators and the account owner see it. Never carries the password hash. */
public record UserDTO(Long id, String email, String firstName, String lastName, UserType userType,
                      UserStatus userStatus) {

    /** What a visitor without an account gets when asking who they are. */
    public static final UserDTO ANONYMOUS =
            new UserDTO(null, null, null, null, UserType.ANONYMOUS, UserStatus.ACTIVE);

    public static UserDTO fromEntity(RegisteredUser user) {
        return new UserDTO(user.getId(), user.getEmail(), user.getFirstname(), user.getLastname(),
                user.getUserType(), user.getUserStatus());
    }
}
