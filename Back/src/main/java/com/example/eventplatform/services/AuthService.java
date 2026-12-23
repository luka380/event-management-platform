package com.example.eventplatform.services;

import com.example.eventplatform.dao.UsersDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.UserLoginDTO;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.security.LoginLimiter;
import com.example.eventplatform.security.PasswordHasher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AuthService {
    @Inject
    UsersDAO usersDAO;
    @Inject
    LoginLimiter limiter;

    /** @param address where the attempt came from, used to limit how many there can be */
    @Transactional
    public RegisteredUser login(UserLoginDTO login, String address) {
        limiter.countAttempt(login.email(), address);
        RegisteredUser user = usersDAO.findByEmail(login.email()).orElse(null);
        if (!PasswordHasher.matches(login.password(), user == null ? null : user.getPasswordHash())) {
            throw new ApiException(ErrorCode.BAD_CREDENTIALS);
        }
        limiter.loginSucceeded(login.email(), address);
        // Only somebody who knows the password learns that the account is deactivated.
        if (!user.isActive()) {
            throw new ApiException(ErrorCode.ACCOUNT_INACTIVE);
        }
        if (PasswordHasher.isLegacy(user.getPasswordHash())) {
            user.setPasswordHash(PasswordHasher.hash(login.password()));
        }
        return user;
    }
}
