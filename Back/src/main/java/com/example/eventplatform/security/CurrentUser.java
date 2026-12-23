package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import jakarta.enterprise.context.RequestScoped;

/** Who sent the request: a logged-in user, a known visitor, or nobody yet. */
@RequestScoped
public class CurrentUser {
    private BaseUser user;
    private BaseUser newVisitor;

    public void set(BaseUser user) {
        this.user = user;
    }

    /** Remembers a visitor that was just stored, so that the answer carries their cookie. */
    public void setNewVisitor(BaseUser visitor) {
        this.user = visitor;
        this.newVisitor = visitor;
    }

    /** The visitor stored during this request, or null. */
    public BaseUser getNewVisitor() {
        return newVisitor;
    }

    /** The id of the user or visitor, or null when there is none yet. */
    public Long getId() {
        return user == null ? null : user.getId();
    }

    /** The logged-in user, or null for visitors. */
    public RegisteredUser getRegistered() {
        return user instanceof RegisteredUser registered ? registered : null;
    }

    public RegisteredUser requireRegistered() {
        RegisteredUser registered = getRegistered();
        if (registered == null) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
        return registered;
    }
}
