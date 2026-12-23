package com.example.eventplatform.migration;

import com.example.eventplatform.security.PasswordHasher;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Replaces the old password hashes, the first 64 bits of an unsalted SHA-256. The passwords themselves are
 * unknown, so the old hash is hashed again with bcrypt. That protects every account at once, also those whose
 * owners never come back. {@link PasswordHasher} still accepts the password, and the login then stores a normal hash.
 * Accounts that never had a real password get none, and cannot log in until an administrator sets one.
 */
public class V3__HashLegacyPasswords extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws SQLException {
        try (var select = context.getConnection().createStatement();
             ResultSet users = select.executeQuery("SELECT id, password FROM registereduser");
             var update = context.getConnection()
                     .prepareStatement("UPDATE registereduser SET passwordhash = ? WHERE id = ?")) {
            while (users.next()) {
                update.setString(1, PasswordHasher.wrapLegacyHash(users.getLong("password")));
                update.setLong(2, users.getLong("id"));
                update.executeUpdate();
            }
        }
        try (var alter = context.getConnection().createStatement()) {
            alter.execute("ALTER TABLE registereduser DROP COLUMN password, ALTER COLUMN passwordhash SET NOT NULL");
        }
    }
}
