package com.example.eventplatform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    @Test
    void hashesWithBcryptAndADifferentSaltEachTime() {
        String hash = PasswordHasher.hash("correct horse");

        assertTrue(hash.startsWith("$2a$12$"));
        assertNotEquals(hash, PasswordHasher.hash("correct horse"));
        assertTrue(PasswordHasher.matches("correct horse", hash));
        assertFalse(PasswordHasher.matches("correct horsf", hash));
        assertFalse(PasswordHasher.matches("", hash));
    }

    @Test
    void anUnknownAccountNeverMatches() {
        assertFalse(PasswordHasher.matches("no account has this password", null));
    }

    @Test
    void computesTheHashOfTheFirstVersion() {
        // Taken from a database the first version wrote.
        assertEquals(-3185500522030618664L, PasswordHasher.legacyHash("old-password-1"));
    }

    @Test
    void acceptsPasswordsFromTheFirstVersionThroughTheWrappedHash() {
        String stored = PasswordHasher.wrapLegacyHash(PasswordHasher.legacyHash("old"));

        assertTrue(PasswordHasher.isLegacy(stored));
        assertTrue(PasswordHasher.matches("old", stored));
        assertFalse(PasswordHasher.matches("new", stored));
        // Knowing the old hash is not enough to log in.
        assertFalse(PasswordHasher.matches(Long.toString(PasswordHasher.legacyHash("old")), stored));
        assertFalse(PasswordHasher.isLegacy(PasswordHasher.hash("old")));
    }

    @Test
    void refusesPasswordsBcryptWouldCutOff() {
        assertFalse(PasswordHasher.isAcceptable("a".repeat(9)));
        assertTrue(PasswordHasher.isAcceptable("a".repeat(10)));
        assertTrue(PasswordHasher.isAcceptable("a".repeat(72)));
        assertFalse(PasswordHasher.isAcceptable("a".repeat(73)));
        assertFalse(PasswordHasher.isAcceptable("š".repeat(37)));

        String hash = PasswordHasher.hash("a".repeat(72));
        assertFalse(PasswordHasher.matches("a".repeat(73), hash));
    }
}
