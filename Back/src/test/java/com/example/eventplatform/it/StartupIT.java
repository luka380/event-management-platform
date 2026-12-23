package com.example.eventplatform.it;

import com.github.dockerjava.api.DockerClient;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.startupcheck.StartupCheckStrategy;
import org.testcontainers.containers.wait.strategy.AbstractWaitStrategy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Starting with a database from the first version, with demo data, and with settings that are wrong. */
class StartupIT {
    @Test
    void aDatabaseFromTheFirstVersionIsUpgraded() throws Exception {
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.sql(resource("/db/migration/V1__original_schema.sql"));
            server.sql(resource("/legacy-data.sql"));
            server.redis("SET", "other-application", "must stay");
            server.backend.start();

            assertTrue(server.sqlValue("SELECT passwordhash FROM registereduser WHERE id = 1").startsWith("legacy:$2a$"));
            assertEquals("0", server.sqlValue("SELECT count(*) FROM information_schema.columns "
                    + "WHERE table_name = 'registereduser' AND column_name = 'password'"));

            Api admin = new Api(server);
            admin.login("old.admin@example.com", "wrong password").expectError(401, "BAD_CREDENTIALS");
            assertEquals("ADMIN", admin.login("old.admin@example.com", "old-password-1").expect(200)
                    .get("userType").asText());
            assertTrue(server.sqlValue("SELECT passwordhash FROM registereduser WHERE id = 1").startsWith("$2a$12$"));
            new Api(server).login("Old.Admin@example.com", "old-password-1").expect(200);
            // There already was an administrator, so the one from the settings is not created.
            assertEquals(1, admin.get("/users").expect(200).get("total").asInt());

            var event = admin.get("/events/1").expect(200);
            assertEquals("[\"java\",\"web\"]", event.get("tags").toString());
            assertEquals("{\"views\":1,\"likes\":1,\"dislikes\":0}", event.get("stats").toString());
            assertEquals("visitor@example.com", admin.get("/events/1/rsvps").expect(200)
                    .get("items").get(0).get("email").asText());
            assertEquals(1, admin.get("/events/1/comments").expect(200).get("items").get(0).get("likes").asInt());

            assertEquals("must stay", server.redis("GET", "other-application"));
        }
    }

    @Test
    void duplicatesThatDifferOnlyInCaseDoNotStopTheUpgrade() throws Exception {
        String longPassword = "long ".repeat(20);
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.sql(resource("/db/migration/V1__original_schema.sql"));
            server.sql(resource("/legacy-data.sql"));
            server.sql("""
                    INSERT INTO baseuser (disc_type, id, userstatus, usertype) VALUES
                        ('REGISTERED', 3, 'ACTIVE', 'EVENT_CREATOR'), ('REGISTERED', 4, 'INACTIVE', 'EVENT_CREATOR'),
                        ('REGISTERED', 5, 'ACTIVE', 'EVENT_CREATOR');
                    INSERT INTO registereduser (id, email, firstname, lastname, password) VALUES
                        (3, 'old.admin@EXAMPLE.com', 'Second', 'Account', %1$s),
                        (4, 'Mina@example.com', 'Older', 'Inactive', %1$s),
                        (5, ' mina@example.com', 'Newer', 'Active', %1$s);
                    INSERT INTO category (id, name, description) VALUES (2, 'MUSIC ', 'Concerts'), (3, 'Sport', 'x');
                    INSERT INTO event (id, createdat, description, location, maxoccupants, startsat, title, author_id,
                        category_id) VALUES (2, now(), 'x', 'x', 0, now(), 'Second event', 3, 2);
                    INSERT INTO rsvp (email, event_id) VALUES ('{broken', 1), ('{"mail":1}', 1),
                        ('{"email":"half\\uD800@example.com"}', 1), ('{"email":"nul\\u0000@example.com"}', 1);
                    SELECT setval('baseuser_id_seq', 5), setval('category_id_seq', 3), setval('event_id_seq', 2);
                    """.formatted(legacyHash(longPassword)));
            server.backend.start();

            // The oldest account that can be used keeps the address, and nobody loses theirs.
            Api admin = new Api(server);
            assertEquals(1, admin.login("old.admin@example.com", "old-password-1").expect(200).get("id").asInt());
            assertEquals(4, admin.get("/users").expect(200).get("total").asInt());
            assertEquals(5, new Api(server).login("mina@example.com", longPassword).expect(200).get("id").asInt());
            assertEquals(3, new Api(server).login("duplicate-3-old.admin@example.com", longPassword).expect(200)
                    .get("id").asInt());
            for (String address : List.of("duplicate-3-old.admin@example.com", "duplicate-4-mina@example.com")) {
                assertTrue(server.backend.getLogs().contains(address), address);
            }

            var categories = admin.get("/categories").expect(200).get("items");
            assertEquals(List.of("Music", "Sport"), categories.findValuesAsText("name"));
            assertEquals("Concerts", categories.get(0).get("description").asText());
            assertEquals(2, admin.get("/categories/1/events").expect(200).get("total").asInt());
            assertEquals(1, admin.get("/events/1/rsvps").expect(200).get("total").asInt());

            // A password longer than bcrypt can take keeps working after it was stored in the new form.
            Api longPasswordUser = new Api(server);
            longPasswordUser.login("mina@example.com", longPassword).expect(200);
            longPasswordUser.login("mina@example.com", longPassword + "x").expectError(401, "BAD_CREDENTIALS");
            assertFalse(server.sqlValue("SELECT passwordhash FROM registereduser WHERE id = 5").startsWith("legacy:"));
        }
    }

    @Test
    void theSettingsRestoreOrCreateAnAdministratorWhenNoneCanSignIn() throws Exception {
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.sql(resource("/db/migration/V1__original_schema.sql"));
            server.sql(resource("/legacy-data.sql"));
            // The first version accepted any password for an account with this value.
            server.sql("UPDATE registereduser SET password = 123 WHERE id = 1");
            server.backend.withEnv("ADMIN_EMAIL", "Old.Admin@example.com").start();

            Api admin = new Api(server);
            admin.login("old.admin@example.com", "any password").expectError(401, "BAD_CREDENTIALS");
            assertEquals(1, admin.login("old.admin@example.com", TestServer.ADMIN_PASSWORD).expect(200)
                    .get("id").asInt());

            server.backend.stop();
            server.sql("UPDATE baseuser SET userstatus = 'INACTIVE' WHERE id = 1");
            server.backend.withEnv("ADMIN_EMAIL", TestServer.ADMIN_EMAIL).start();
            assertEquals("ADMIN", new Api(server).login(TestServer.ADMIN_EMAIL, TestServer.ADMIN_PASSWORD).expect(200)
                    .get("userType").asText());
            assertEquals("INACTIVE", server.sqlValue("SELECT userstatus FROM baseuser WHERE id = 1"));
        }
    }

    @Test
    void theBackendWaitsForADatabaseThatStartsLater() {
        try (TestServer server = new TestServer()) {
            server.redis.start();
            var database = CompletableFuture.runAsync(server.database::start,
                    CompletableFuture.delayedExecutor(20, TimeUnit.SECONDS));
            server.backend.start();
            database.join();
            new Api(server).get("/events").expect(200);
        }
    }

    @Test
    void demoDataIsCreatedOnceAndOnlyInAnEmptyDatabase() {
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.backend.withEnv("DEMO_DATA", "true").withEnv("DEMO_PASSWORD", Api.PASSWORD).start();
            Api visitor = new Api(server);
            assertEquals(9, visitor.get("/events").expect(200).get("total").asInt());
            visitor.login("ana@example.com", Api.PASSWORD).expect(200);
            new Api(server).login("inactive@example.com", Api.PASSWORD).expectError(403, "ACCOUNT_INACTIVE");

            server.backend.stop();
            server.backend.start();
            assertEquals(9, new Api(server).get("/events").expect(200).get("total").asInt());
        }
    }

    @Test
    void theContainerStopsWhenARequiredSettingIsMissing() {
        try (TestServer server = new TestServer()) {
            server.backend.withEnv("JWT_SECRET", "").withEnv("ADMIN_PASSWORD", "");
            assertStops(server, "not set, see README.md: JWT_SECRET ADMIN_PASSWORD");
        }
    }

    @Test
    void theContainerStopsWhenTheApplicationCannotStart() {
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.backend.withEnv("ADMIN_PASSWORD", "short");
            assertStops(server, "The application did not start");
            assertTrue(server.backend.getLogs().contains("ADMIN_EMAIL or ADMIN_PASSWORD is not valid"));
            assertFalse(server.backend.getLogs().contains("short"));
        }
    }

    /** Waits for the container to end by itself, which Testcontainers normally treats as a failed start. */
    private static void assertStops(TestServer server, String message) {
        server.backend.withStartupCheckStrategy(new StartupCheckStrategy() {
            @Override
            public StartupStatus checkStartupState(DockerClient docker, String containerId) {
                return Boolean.TRUE.equals(getCurrentState(docker, containerId).getRunning())
                        ? StartupStatus.NOT_YET_KNOWN : StartupStatus.SUCCESSFUL;
            }
        }.withTimeout(Duration.ofMinutes(4)));
        server.backend.waitingFor(new AbstractWaitStrategy() {
            @Override
            protected void waitUntilReady() {
                // Nothing to wait for, the container has already ended.
            }
        });
        // Otherwise Testcontainers waits for the port of a container that no longer runs.
        server.backend.setExposedPorts(List.of());
        server.backend.start();

        assertEquals(1, server.backend.getCurrentContainerInfo().getState().getExitCodeLong());
        assertTrue(server.backend.getLogs().contains(message));
    }

    /** SQL that computes a password hash the way the first version did. */
    private static String legacyHash(String password) {
        return "('x' || left(encode(sha256(convert_to('" + password + "salty', 'UTF8')), 'hex'), 16))::bit(64)::bigint";
    }

    private static String resource(String name) throws Exception {
        try (var stream = StartupIT.class.getResourceAsStream(name)) {
            return new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
