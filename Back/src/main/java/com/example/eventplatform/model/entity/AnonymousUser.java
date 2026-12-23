package com.example.eventplatform.model.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** A visitor without an account. Stored so that views and reactions count once per visitor. */
@Entity
@DiscriminatorValue("ANONYMOUS")
public class AnonymousUser extends BaseUser {
    public AnonymousUser() {
        setUserType(UserType.ANONYMOUS);
    }
}
