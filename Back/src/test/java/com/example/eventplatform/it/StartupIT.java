package com.example.eventplatform.it;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.wait.strategy.Wait;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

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
    void demoDataIsCreatedOnceAndOnlyInAnEmptyDatabase() {
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.backend.withEnv("DEMO_DATA", "true").withEnv("DEMO_PASSWORD", Api.PASSWORD).start();
            Api visitor = new Api(server);
            assertEquals(9, visitor.get("/events").expect(200).get("total").asInt());
            visitor.login("ana@example.com", Api.PASSWORD).expect(200);
            new Api(server).login("neaktivan@example.com", Api.PASSWORD).expectError(403, "ACCOUNT_INACTIVE");

            server.backend.stop();
            server.backend.start();
            assertEquals(9, new Api(server).get("/events").expect(200).get("total").asInt());
        }
    }

    @Test
    void theContainerStopsWhenARequiredSettingIsMissing() throws Exception {
        try (TestServer server = new TestServer()) {
            server.backend.withEnv("JWT_SECRET", "").withEnv("ADMIN_PASSWORD", "");
            assertStops(server, "not set, see README.md: JWT_SECRET ADMIN_PASSWORD");
        }
    }

    @Test
    void theContainerStopsWhenTheApplicationCannotStart() throws Exception {
        try (TestServer server = new TestServer()) {
            server.startStorage();
            server.backend.withEnv("ADMIN_PASSWORD", "short");
            assertStops(server, "The application did not start");
            assertTrue(server.backend.getLogs().contains("ADMIN_EMAIL or ADMIN_PASSWORD is not valid"));
            assertFalse(server.backend.getLogs().contains("short"));
        }
    }

    private static void assertStops(TestServer server, String message) throws InterruptedException {
        server.backend.waitingFor(Wait.forLogMessage(".*" + message + ".*", 1)
                .withStartupTimeout(Duration.ofMinutes(4)));
        try {
            server.backend.start();
        } catch (Exception e) {
            // The container may already be gone when Testcontainers looks at it.
        }
        long deadline = System.nanoTime() + Duration.ofMinutes(1).toNanos();
        while (Objects.requireNonNull(server.backend.getCurrentContainerInfo().getState()).getRunning() == Boolean.TRUE
                && System.nanoTime() < deadline) {
            Thread.sleep(200);
        }
        assertEquals(Map.of("running", false, "exitCode", 1L), Map.of(
                "running", server.backend.getCurrentContainerInfo().getState().getRunning(),
                "exitCode", server.backend.getCurrentContainerInfo().getState().getExitCodeLong()));
        assertTrue(server.backend.getLogs().contains(message));
    }

    private static String resource(String name) throws Exception {
        try (var stream = StartupIT.class.getResourceAsStream(name)) {
            return new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
