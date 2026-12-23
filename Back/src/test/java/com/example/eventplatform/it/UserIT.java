package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserIT {
    @Test
    void isCreatedChangedListedAndDeleted() throws Exception {
        Api admin = Api.admin();
        String email = Api.unique("ana") + "@example.com";
        JsonNode created = admin.post("/users", Api.user(email.toUpperCase(), "EVENT_CREATOR")).expect(201);
        long id = created.get("id").asLong();
        assertEquals(email, created.get("email").asText());
        assertFalse(created.toString().toLowerCase().contains("password"));
        assertTrue(TestServer.shared().sqlValue("SELECT passwordhash FROM registereduser WHERE id = " + id)
                .startsWith("$2a$12$"));

        JsonNode changed = admin.put("/users/" + id, Map.of("email", email, "firstName", "Ana", "lastName", "Nova",
                "userType", "ADMIN")).expect(200);
        assertEquals("ADMIN", changed.get("userType").asText());
        Api.visitor().login(email, Api.PASSWORD).expect(200);

        JsonNode page = admin.get("/users?size=100").expect(200);
        assertTrue(page.get("items").findValuesAsText("email").contains(email));
        assertFalse(page.get("items").findValuesAsText("userType").contains("ANONYMOUS"));
        assertFalse(page.toString().toLowerCase().contains("password"));

        admin.delete("/users/" + id).expect(204);
        Api.visitor().login(email, Api.PASSWORD).expectError(401, "BAD_CREDENTIALS");
        admin.delete("/users/" + id).expectError(404, "NOT_FOUND");
    }

    @Test
    void administratorsCannotLockThemselvesOut() {
        Api admin = Api.admin();
        JsonNode self = admin.get("/auth").expect(200);
        String path = "/users/" + self.get("id");

        admin.delete(path).expectError(409, "OWN_ACCOUNT");
        admin.post(path + "/deactivate", null).expectError(409, "OWN_ACCOUNT");
        admin.put(path, Map.of("email", TestServer.ADMIN_EMAIL, "firstName", "A", "lastName", "B",
                "userType", "EVENT_CREATOR")).expectError(409, "OWN_ACCOUNT");
    }

    @Test
    void otherAdministratorsAreDemotedBeforeTheyAreDeactivated() {
        Api admin = Api.admin();
        JsonNode other = Api.createUser("ADMIN");
        String path = "/users/" + other.get("id");
        Map<String, Object> body = new HashMap<>(Api.user(other.get("email").asText(), "EVENT_CREATOR"));

        admin.post(path + "/deactivate", null).expectError(409, "ADMIN_ACCOUNT");
        admin.put(path, body).expect(200);
        assertEquals("INACTIVE", admin.post(path + "/deactivate", null).expect(200).get("userStatus").asText());
    }

    @Test
    void anAuthorCannotBeDeletedButCanBeDeactivated() {
        Api creator = Api.creator();
        long id = creator.get("/auth").expect(200).get("id").asLong();
        creator.createEvent(Map.of());
        Api admin = Api.admin();

        admin.delete("/users/" + id).expectError(409, "USER_HAS_EVENTS");
        admin.post("/users/" + id + "/deactivate", null).expect(200);
    }

    @Test
    void visitorsAreNotAccountsAndCannotBeChanged() throws Exception {
        long event = Api.creator().createEvent(Map.of());
        Api visitor = Api.visitor();
        visitor.post("/events/" + event + "/view", null).expect(204);
        String path = "/users/" + TestServer.shared()
                .sqlValue("SELECT user_id FROM usereventtracking WHERE event_id = " + event);

        Api admin = Api.admin();
        admin.post(path + "/deactivate", null).expectError(404, "NOT_FOUND");
        admin.put(path, Api.user("x@example.com", "ADMIN")).expectError(404, "NOT_FOUND");
        admin.delete(path).expectError(404, "NOT_FOUND");
    }

    @Test
    void refusesBadInput() {
        Api admin = Api.admin();
        String taken = Api.createUser("EVENT_CREATOR").get("email").asText();
        admin.post("/users", Api.user(taken.toUpperCase(), "ADMIN")).expectError(409, "EMAIL_TAKEN");

        Map<String, Object> body = new HashMap<>(Api.user("not an address", "ANONYMOUS"));
        body.put("password", "short");
        JsonNode fields = admin.post("/users", body).expect(400).get("fields");
        assertTrue(fields.has("email") && fields.has("userType") && fields.has("password"));

        body = new HashMap<>(Api.user(Api.unique("a") + "@example.com", "ADMIN"));
        body.remove("password");
        assertTrue(admin.post("/users", body).expect(400).get("fields").has("password"));
    }
}
