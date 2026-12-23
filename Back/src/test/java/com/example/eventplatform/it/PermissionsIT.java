package com.example.eventplatform.it;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Goes through every endpoint that is not open to everybody. */
class PermissionsIT {
    @Test
    void visitorsCannotChangeAnythingButTheirOwnReactions() {
        Api admin = Api.admin();
        long event = admin.createEvent(Map.of());
        long category = admin.createCategory();
        long comment = admin.post("/events/" + event + "/comments", Map.of("text", "Hi")).expect(201).get("id").asLong();
        Api visitor = Api.visitor();

        for (Api.Answer answer : List.of(
                visitor.post("/events", admin.eventBody()),
                visitor.put("/events/" + event, admin.eventBody()),
                visitor.delete("/events/" + event),
                visitor.get("/events/" + event + "/rsvps"),
                visitor.delete("/comments/" + comment),
                visitor.post("/categories", Map.of("name", "x", "description", "x")),
                visitor.put("/categories/" + category, Map.of("name", "x", "description", "x")),
                visitor.delete("/categories/" + category),
                visitor.get("/users"),
                visitor.post("/users", Api.user("x@example.com", "ADMIN")),
                visitor.put("/users/1", Api.user("x@example.com", "ADMIN")),
                visitor.delete("/users/1"),
                visitor.post("/users/1/activate", null),
                visitor.post("/users/1/deactivate", null))) {
            answer.expectError(401, "UNAUTHENTICATED");
        }
    }

    @Test
    void eventCreatorsCannotManageUsersOrTheEventsOfOthers() {
        Api owner = Api.creator();
        long event = owner.createEvent(Map.of("maxCapacity", 5));
        long comment = owner.post("/events/" + event + "/comments", Map.of("text", "Hi")).expect(201).get("id").asLong();
        Api other = Api.creator();

        for (Api.Answer answer : List.of(
                other.put("/events/" + event, other.eventBody()),
                other.delete("/events/" + event),
                other.get("/events/" + event + "/rsvps"),
                other.delete("/comments/" + comment),
                other.get("/users"),
                other.post("/users", Api.user("x@example.com", "ADMIN")),
                other.put("/users/1", Api.user("x@example.com", "ADMIN")),
                other.delete("/users/1"),
                other.post("/users/1/activate", null),
                other.post("/users/1/deactivate", null))) {
            answer.expectError(403, "FORBIDDEN");
        }

        owner.get("/events/" + event + "/rsvps").expect(200);
        owner.delete("/comments/" + comment).expect(204);
        owner.delete("/events/" + event).expect(204);
    }

    @Test
    void administratorsManageTheEventsOfOthersWithoutTakingThemOver() {
        Api creator = Api.creator();
        long author = creator.get("/auth").expect(200).get("id").asLong();
        long event = creator.createEvent(Map.of());
        Api admin = Api.admin();

        assertEquals(author, admin.put("/events/" + event, admin.eventBody()).expect(200)
                .get("author").get("id").asLong());
        admin.get("/events/" + event + "/rsvps").expect(200);
        admin.delete("/events/" + event).expect(204);
    }

    @Test
    void theAuthorCannotBeChosenInTheRequest() {
        Api creator = Api.creator();
        Map<String, Object> body = creator.eventBody();
        body.put("author", Map.of("id", 1));

        Api.Answer answer = creator.post("/events", body);

        if (answer.status() == 201) {
            assertEquals(creator.get("/auth").expect(200).get("id"), answer.body().get("author").get("id"));
        } else {
            answer.expectError(400, "MALFORMED_REQUEST");
        }
    }
}
