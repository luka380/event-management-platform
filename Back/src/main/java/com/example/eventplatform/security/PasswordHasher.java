package com.example.eventplatform.security;

import org.springframework.security.crypto.bcrypt.BCrypt;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/** Hashes passwords with bcrypt. */
public final class PasswordHasher {
    /** Each step doubles the work. 12 takes roughly a quarter of a second. */
    private static final int COST = 12;
    private static final int MIN_LENGTH = 10;
    /** bcrypt ignores everything after this many bytes. */
    private static final int MAX_BYTES = 72;
    public static final String RULES = "must have at least " + MIN_LENGTH + " characters and at most "
            + MAX_BYTES + " bytes";

    private static final String LEGACY_PREFIX = "legacy:";
    /** For passwords from the first version that are longer than bcrypt takes. New ones cannot be that long. */
    private static final String LONG_PREFIX = "sha256:";
    /** Stored for accounts nobody can log in to. */
    public static final String NO_PASSWORD = "none";
    /** The first version accepted every password for an account with this value. */
    private static final long LEGACY_BACKDOOR = 123;
    /** What the first version stored for an account that was created without a password. */
    private static final long LEGACY_MISSING = legacyHash("null");
    /** Checked when the account does not exist, so that both cases take equally long. */
    private static final String DUMMY_HASH = hash("no account has this password");

    private PasswordHasher() {
    }

    public static boolean isAcceptable(String password) {
        return password.length() >= MIN_LENGTH && !isTooLong(password) && password.indexOf('\0') < 0;
    }

    public static String hash(String password) {
        if (isTooLong(password)) {
            return LONG_PREFIX + BCrypt.hashpw(digest(password), BCrypt.gensalt(COST));
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(COST));
    }

    /** @param storedHash the hash from the database, or null when there is no such account */
    public static boolean matches(String password, String storedHash) {
        if (storedHash == null || storedHash.equals(NO_PASSWORD)) {
            BCrypt.checkpw(digest(password), DUMMY_HASH);
            return false;
        }
        if (isLegacy(storedHash)) {
            return BCrypt.checkpw(Long.toString(legacyHash(password)), storedHash.substring(LEGACY_PREFIX.length()));
        }
        if (storedHash.startsWith(LONG_PREFIX)) {
            return BCrypt.checkpw(digest(password), storedHash.substring(LONG_PREFIX.length()));
        }
        boolean matches = BCrypt.checkpw(isTooLong(password) ? "" : password, storedHash);
        return matches && !isTooLong(password);
    }

    /** True for accounts from the first version until their next login. */
    public static boolean isLegacy(String storedHash) {
        return storedHash.startsWith(LEGACY_PREFIX);
    }

    public static String wrapLegacyHash(long legacyHash) {
        if (legacyHash == LEGACY_BACKDOOR || legacyHash == LEGACY_MISSING) {
            return NO_PASSWORD;
        }
        return LEGACY_PREFIX + hash(Long.toString(legacyHash));
    }

    /** What the first version stored: the first 8 bytes of a SHA-256 with a fixed suffix. */
    static long legacyHash(String password) {
        return ByteBuffer.wrap(sha256(password + "salty")).getLong();
    }

    /** Text of a fixed length that stands for the whole password. */
    private static String digest(String password) {
        return Base64.getEncoder().encodeToString(sha256(password));
    }

    private static byte[] sha256(String text) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
    }
}
