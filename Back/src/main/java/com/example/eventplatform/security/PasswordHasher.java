package com.example.eventplatform.security;

import org.springframework.security.crypto.bcrypt.BCrypt;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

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
    /** Checked when the account does not exist, so that both cases take equally long. */
    private static final String DUMMY_HASH = hash("no account has this password");

    private PasswordHasher() {
    }

    public static boolean isAcceptable(String password) {
        return password.length() >= MIN_LENGTH && !isTooLong(password) && password.indexOf('\0') < 0;
    }

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(COST));
    }

    /** @param storedHash the hash from the database, or null when there is no such account */
    public static boolean matches(String password, String storedHash) {
        String input = isTooLong(password) ? "" : password;
        if (storedHash == null) {
            BCrypt.checkpw(input, DUMMY_HASH);
            return false;
        }
        if (isLegacy(storedHash)) {
            return BCrypt.checkpw(Long.toString(legacyHash(password)), storedHash.substring(LEGACY_PREFIX.length()));
        }
        return BCrypt.checkpw(input, storedHash) && !isTooLong(password);
    }

    /** True for accounts from the first version until their next login. */
    public static boolean isLegacy(String storedHash) {
        return storedHash.startsWith(LEGACY_PREFIX);
    }

    public static String wrapLegacyHash(long legacyHash) {
        return LEGACY_PREFIX + hash(Long.toString(legacyHash));
    }

    /** What the first version stored: the first 8 bytes of a SHA-256 with a fixed suffix. */
    static long legacyHash(String password) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((password + "salty").getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.wrap(digest).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
    }
}
