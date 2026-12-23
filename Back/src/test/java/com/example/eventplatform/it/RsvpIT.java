package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RsvpIT {
    @Test
    void theOrganizerSeesWhoSignedUp() {
        Api creator = Api.creator();
        long event = creator.createEvent(Map.of("maxCapacity", 2));

        JsonNode status = signUp(event, "Ana@Example.com").expect(201);
        assertEquals("{\"signUps\":1,\"maxCapacity\":2}", status.toString());
        signUp(event, "ana@example.com").expectError(409, "ALREADY_SIGNED_UP");
        signUp(event, "marko@example.com").expect(201);
        signUp(event, "late@example.com").expectError(409, "EVENT_FULL");

        assertEquals(2, Api.visitor().get("/events/" + event).expect(200).get("signUps").asInt());
        JsonNode list = creator.get("/events/" + event + "/rsvps").expect(200);
        assertEquals(List.of("ana@example.com", "marko@example.com"), list.get("items").findValuesAsText("email"));
    }

    @Test
    void theLastPlaceIsGivenOnlyOnce() {
        long event = Api.creator().createEvent(Map.of("maxCapacity", 3));

        long accepted = IntStream.range(0, 20).parallel()
                .filter(i -> signUp(event, "guest" + i + "@example.com").status() == 201).count();

        assertEquals(3, accepted);
        assertEquals(3, Api.visitor().get("/events/" + event).expect(200).get("signUps").asInt());
    }

    @Test
    void isRefusedForEventsWithoutSignUpAndForEventsThatStarted() throws Exception {
        Api creator = Api.creator();
        signUp(creator.createEvent(Map.of()), "a@example.com").expectError(409, "SIGN_UP_NOT_OFFERED");

        long started = creator.createEvent(Map.of("maxCapacity", 2));
        TestServer.shared().sql("UPDATE event SET startsat = '2020-01-01 10:00' WHERE id = " + started);
        signUp(started, "a@example.com").expectError(409, "EVENT_STARTED");
        signUp(0, "a@example.com").expectError(404, "NOT_FOUND");
        signUp(started, "not an address").expectError(400, "VALIDATION_FAILED");
    }

    @Test
    void capacityCannotDropBelowTheNumberOfSignUps() {
        Api creator = Api.creator();
        Map<String, Object> body = creator.eventBody();
        body.put("maxCapacity", 5);
        long event = creator.post("/events", body).expect(201).get("id").asLong();
        signUp(event, "a@example.com").expect(201);
        signUp(event, "b@example.com").expect(201);

        body.put("maxCapacity", 1);
        creator.put("/events/" + event, body).expectError(409, "CAPACITY_TOO_LOW");
        body.put("maxCapacity", 2);
        creator.put("/events/" + event, body).expect(200);
    }

    private static Api.Answer signUp(long event, String email) {
        return Api.visitor().post("/events/" + event + "/rsvps", Map.of("email", email));
    }
}
