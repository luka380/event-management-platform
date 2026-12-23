package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.net.HttpCookie;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthIT {
    @Test
    void loggingInWorksRightAfterRedisWasRestarted() throws Exception {
        Api.admin();
        // What a restart does to the open connections.
        TestServer.shared().redis("CLIENT", "KILL", "TYPE", "normal");
        new Api(TestServer.shared()).login(TestServer.ADMIN_EMAIL, TestServer.ADMIN_PASSWORD).expect(200);
    }

    @Test
    void theCookieKeepsTheUserLoggedInUntilTheyLogOut() {
        Api api = Api.visitor();
        assertEquals("ANONYMOUS", api.get("/auth").expect(200).get("userType").asText());

        JsonNode user = api.login("ADMIN@example.com", TestServer.ADMIN_PASSWORD).expect(200);
        assertEquals("ADMIN", user.get("userType").asText());
        HttpCookie cookie = api.cookies.getCookieStore().getCookies().getFirst();
        assertTrue(cookie.isHttpOnly());
        assertFalse(user.toString().toLowerCase().contains("password"));

        assertEquals(TestServer.ADMIN_EMAIL, api.get("/auth").expect(200).get("email").asText());
        api.get("/users").expect(200);

        api.post("/auth/logout", null).expect(204);
        assertEquals("ANONYMOUS", api.get("/auth").expect(200).get("userType").asText());
        api.get("/users").expectError(401, "UNAUTHENTICATED");
    }

    @Test
    void aWrongPasswordAndAnUnknownAccountLookTheSame() {
        String email = Api.createUser("EVENT_CREATOR").get("email").asText();

        Api.visitor().login(email, "wrong password").expectError(401, "BAD_CREDENTIALS");
        Api.visitor().login("nobody@example.com", "wrong password").expectError(401, "BAD_CREDENTIALS");
    }

    @Test
    void deactivatingAnAccountEndsItsLoginAndPreventsNewOnes() {
        JsonNode user = Api.createUser("EVENT_CREATOR");
        String email = user.get("email").asText();
        Api creator = Api.visitor();
        creator.login(email, Api.PASSWORD).expect(200);

        Api.admin().post("/users/" + user.get("id") + "/deactivate", null).expect(200);

        creator.get("/auth").expectError(401, "UNAUTHENTICATED");
        assertEquals("ANONYMOUS", creator.get("/auth").expect(200).get("userType").asText());
        creator.login(email, Api.PASSWORD).expectError(403, "ACCOUNT_INACTIVE");
        creator.login(email, "wrong password").expectError(401, "BAD_CREDENTIALS");

        Api.admin().post("/users/" + user.get("id") + "/activate", null).expect(200);
        creator.login(email, Api.PASSWORD).expect(200);
    }

    @Test
    void aNewPasswordEndsExistingLogins() {
        JsonNode user = Api.createUser("EVENT_CREATOR");
        String email = user.get("email").asText();
        Api creator = Api.visitor();
        creator.login(email, Api.PASSWORD).expect(200);

        Api.admin().put("/users/" + user.get("id"), Map.of("email", email, "firstName", "A", "lastName", "B",
                "userType", "EVENT_CREATOR", "password", "another password")).expect(200);

        creator.get("/auth").expect(401);
        creator.login(email, Api.PASSWORD).expect(401);
        creator.login(email, "another password").expect(200);
    }

    @Test
    void fiveFailedLoginsLockTheAccountForAWhile() throws Exception {
        String email = Api.createUser("EVENT_CREATOR").get("email").asText();
        for (int i = 0; i < 5; i++) {
            Api.visitor().login(email, "wrong password").expectError(401, "BAD_CREDENTIALS");
        }

        Api.Answer refused = Api.visitor().login(email, Api.PASSWORD);

        refused.expectError(429, "TOO_MANY_ATTEMPTS");
        int wait = Integer.parseInt(refused.response().headers().firstValue("Retry-After").orElseThrow());
        assertTrue(wait > 0 && wait <= 15 * 60);

        TestServer.shared().redis("DEL", "event-platform:login:account:" + email);
        Api.visitor().login(email, Api.PASSWORD).expect(200);
    }

    @Test
    void successfulLoginsAreNotLimited() {
        String email = Api.createUser("EVENT_CREATOR").get("email").asText();
        for (int i = 0; i < 7; i++) {
            Api.visitor().login(email, Api.PASSWORD).expect(200);
        }
    }

    @Test
    void refusesUnreadableAndIncompleteBodies() {
        Api.visitor().post("/auth/login", "{").expectError(400, "MALFORMED_REQUEST");
        Api.visitor().post("/auth/login", "").expectError(400, "VALIDATION_FAILED");
        JsonNode error = Api.visitor().post("/auth/login", Map.of("email", "")).expect(400);
        assertTrue(error.get("fields").has("email") && error.get("fields").has("password"));
    }
}
