package com.example.eventplatform.model.entity;

/** Who wrote a comment, as it was when they wrote it. */
public enum CommentAuthor {
    /** The author of the event. */
    ORGANIZER,
    /** Somebody else with an account. */
    STAFF,
    /** Anybody, under a name of their choice. */
    GUEST;

    /** @param user the logged-in user, or null for a visitor */
    public static CommentAuthor of(RegisteredUser user, Event event) {
        if (user == null) {
            return GUEST;
        }
        return user.getId().equals(event.getAuthor().getId()) ? ORGANIZER : STAFF;
    }
}
