package com.example.eventplatform.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Locale;

@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("REGISTERED")
public class RegisteredUser extends BaseUser {
    /** Always stored in lower case, see {@link #setEmail}. */
    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String firstname;

    @Column(nullable = false)
    private String lastname;

    /** Written and checked only by {@link com.example.eventplatform.security.PasswordHasher}. */
    @Column(nullable = false)
    private String passwordHash;

    /** Part of every login token. Raising it ends all existing logins of this user. */
    @Column(nullable = false)
    private int tokenVersion;

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public void setEmail(String email) {
        this.email = normalizeEmail(email);
    }

    public String getFullName() {
        return firstname + " " + lastname;
    }

    public boolean isAdmin() {
        return getUserType() == UserType.ADMIN;
    }
}
