package com.example.eventplatform.services;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.dao.EventDAO;
import com.example.eventplatform.dao.UsersDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.model.dto.UserDTO;
import com.example.eventplatform.model.dto.UserRequestDTO;
import com.example.eventplatform.model.entity.AnonymousUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.model.entity.UserStatus;
import com.example.eventplatform.model.entity.UserType;
import com.example.eventplatform.security.CurrentUser;
import com.example.eventplatform.security.PasswordHasher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@ApplicationScoped
@Transactional
public class UserService {
    private static final Logger LOG = Logger.getLogger(UserService.class.getName());

    @Inject
    UsersDAO usersDAO;
    @Inject
    EventDAO eventDAO;
    @Inject
    CurrentUser currentUser;
    @Inject
    AppConfig config;
    @Inject
    Validator validator;

    public Optional<RegisteredUser> findRegistered(Long id) {
        return usersDAO.findRegistered(id);
    }

    public Optional<AnonymousUser> findVisitor(Long id) {
        return usersDAO.findVisitor(id);
    }

    public PageDTO<UserDTO> getUsers(int page, int size) {
        return new PageDTO<>(usersDAO.getRegistered(page, size).stream().map(UserDTO::fromEntity).toList(),
                usersDAO.countRegistered(), page, size);
    }

    public UserDTO createUser(UserRequestDTO request) {
        if (request.password() == null) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, Map.of("password", PasswordHasher.RULES));
        }
        RegisteredUser user = new RegisteredUser();
        apply(request, user);
        return UserDTO.fromEntity((RegisteredUser) usersDAO.insert(user));
    }

    public UserDTO updateUser(Long id, UserRequestDTO request) {
        RegisteredUser user = find(id);
        if (isCurrentUser(user) && request.userType() != user.getUserType()) {
            throw new ApiException(ErrorCode.OWN_ACCOUNT);
        }
        apply(request, user);
        return UserDTO.fromEntity(user);
    }

    public void deleteUser(Long id) {
        RegisteredUser user = find(id);
        if (isCurrentUser(user)) {
            throw new ApiException(ErrorCode.OWN_ACCOUNT);
        }
        if (eventDAO.existsByAuthor(id)) {
            throw new ApiException(ErrorCode.USER_HAS_EVENTS);
        }
        usersDAO.delete(user);
    }

    public UserDTO activateUser(Long id) {
        RegisteredUser user = find(id);
        user.setUserStatus(UserStatus.ACTIVE);
        return UserDTO.fromEntity(user);
    }

    public UserDTO deactivateUser(Long id) {
        RegisteredUser user = find(id);
        if (isCurrentUser(user)) {
            throw new ApiException(ErrorCode.OWN_ACCOUNT);
        }
        if (user.isAdmin()) {
            throw new ApiException(ErrorCode.ADMIN_ACCOUNT);
        }
        user.setUserStatus(UserStatus.INACTIVE);
        return UserDTO.fromEntity(user);
    }

    /**
     * Runs at every start. When there is no administrator who can log in, the account with ADMIN_EMAIL becomes one,
     * with the password from the settings. It is created if it does not exist.
     */
    public void ensureAdminCanLogIn() {
        if (usersDAO.anAdminCanLogIn()) {
            return;
        }
        RegisteredUser admin = usersDAO.findByEmail(config.getAdminEmail()).orElseGet(RegisteredUser::new);
        boolean isNew = admin.getId() == null;
        var request = new UserRequestDTO(config.getAdminEmail(), isNew ? "Admin" : admin.getFirstname(),
                isNew ? "Admin" : admin.getLastname(), UserType.ADMIN, config.getAdminPassword());
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new IllegalStateException("ADMIN_EMAIL or ADMIN_PASSWORD is not valid: "
                    + new ConstraintViolationException(violations).getMessage());
        }
        apply(request, admin);
        admin.setUserStatus(UserStatus.ACTIVE);
        if (isNew) {
            usersDAO.insert(admin);
        }
        LOG.info(isNew ? "Created an administrator from ADMIN_EMAIL"
                : "No administrator could log in, so the account of ADMIN_EMAIL was made one");
    }

    /** Repeated at every start until an administrator has changed the addresses. */
    public void reportRenamedDuplicates() {
        List<RegisteredUser> renamed = usersDAO.findRenamedDuplicates();
        if (!renamed.isEmpty()) {
            LOG.warning("Several accounts had the same email address apart from upper and lower case. These were given "
                    + "another one, and need an administrator to change it, see README.md: "
                    + renamed.stream().map(RegisteredUser::getEmail).collect(Collectors.joining(", ")));
        }
    }

    private void apply(UserRequestDTO request, RegisteredUser user) {
        usersDAO.findByEmail(request.email())
                .filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new ApiException(ErrorCode.EMAIL_TAKEN);
                });
        user.setEmail(request.email());
        user.setFirstname(request.firstName().strip());
        user.setLastname(request.lastName().strip());
        user.setUserType(request.userType());
        if (request.password() != null) {
            user.setPasswordHash(PasswordHasher.hash(request.password()));
            user.setTokenVersion(user.getTokenVersion() + 1);
        }
    }

    private boolean isCurrentUser(RegisteredUser user) {
        return user.getId().equals(currentUser.requireRegistered().getId());
    }

    private RegisteredUser find(Long id) {
        return usersDAO.findRegistered(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
