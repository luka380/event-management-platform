package com.example.eventplatform.errors;

import jakarta.ws.rs.core.Response.Status;

/** Everything that can go wrong for a caller. The frontend has a text for each. */
public enum ErrorCode {
    VALIDATION_FAILED(400, "Some fields are not valid"),
    MALFORMED_REQUEST(400, "The request could not be read"),
    UNAUTHENTICATED(401, "Log in to do this"),
    BAD_CREDENTIALS(401, "Wrong email or password"),
    ACCOUNT_INACTIVE(403, "This account is deactivated"),
    FORBIDDEN(403, "You are not allowed to do this"),
    NOT_FOUND(404, "Not found"),
    EMAIL_TAKEN(409, "Another account uses this email address"),
    CATEGORY_NAME_TAKEN(409, "There is already a category with this name"),
    CATEGORY_IN_USE(409, "The category still has events"),
    USER_HAS_EVENTS(409, "The user still has events, deactivate the account instead"),
    OWN_ACCOUNT(409, "You cannot delete, deactivate or demote yourself"),
    ADMIN_ACCOUNT(409, "Administrators cannot be deactivated, change their role first"),
    START_IN_PAST(400, "The event must start in the future"),
    CAPACITY_TOO_LOW(409, "More people have already signed up"),
    SIGN_UP_NOT_OFFERED(409, "This event does not take sign-ups"),
    EVENT_STARTED(409, "The event has already started"),
    EVENT_FULL(409, "All places are taken"),
    ALREADY_SIGNED_UP(409, "This email address is already signed up"),
    CONFLICT(409, "The data was changed in the meantime"),
    TOO_MANY_ATTEMPTS(429, "Too many login attempts, try again later"),
    SERVER_ERROR(500, "Something went wrong on the server"),
    UNAVAILABLE(503, "The service is temporarily unavailable");

    private final int status;
    private final String message;

    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int status() {
        return status;
    }

    public String message() {
        return message;
    }

    /** For errors the server itself raises, such as an unknown address or a wrong method. */
    static ErrorCode forStatus(int status) {
        return switch (Status.fromStatusCode(status)) {
            case UNAUTHORIZED -> UNAUTHENTICATED;
            case FORBIDDEN -> FORBIDDEN;
            case NOT_FOUND -> NOT_FOUND;
            case null, default -> status < 500 ? MALFORMED_REQUEST : SERVER_ERROR;
        };
    }
}
