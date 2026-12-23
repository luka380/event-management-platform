package com.example.eventplatform.it;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventIT {
    @Test
    void isCreatedShownChangedAndDeletedWithEverythingAttached() throws Exception {
        Api creator = Api.creator();
        Map<String, Object> body = creator.eventBody();
        body.putAll(Map.of("description", "Long ".repeat(200), "maxCapacity", 10, "tags", List.of("Java", " java ", "Web")));
        long id = creator.post("/events", body).expect(201).get("id").asLong();

        JsonNode event = Api.visitor().get("/events/" + id).expect(200);
        assertEquals(body.get("title"), event.get("title").asText());
        assertEquals(body.get("startsAt"), event.get("startsAt").asText());
        assertEquals("[\"java\",\"web\"]", event.get("tags").toString());
        assertEquals("Test", event.get("author").get("firstName").asText());
        assertFalse(event.toString().contains("@"), "Email addresses are not public");
        assertFalse(event.get("started").asBoolean());

        body.putAll(Map.of("title", "Changed", "tags", List.of("new")));
        body.remove("maxCapacity");
        creator.put("/events/" + id, body).expect(200);
        event = Api.visitor().get("/events/" + id).expect(200);
        assertEquals("Changed", event.get("title").asText());
        assertEquals("[\"new\"]", event.get("tags").toString());
        assertTrue(event.get("maxCapacity").isNull());

        body.put("maxCapacity", 3);
        creator.put("/events/" + id, body).expect(200);
        Api.visitor().post("/events/" + id + "/comments", Map.of("authorName", "A", "text", "B")).expect(201);
        Api.visitor().post("/events/" + id + "/rsvps", Map.of("email", "a@example.com")).expect(201);
        Api.visitor().post("/events/" + id + "/view", null).expect(204);
        creator.delete("/events/" + id).expect(204);
        Api.visitor().get("/events/" + id).expectError(404, "NOT_FOUND");
        assertEquals("0", TestServer.shared().sqlValue("SELECT (SELECT count(*) FROM comment WHERE event_id = " + id
                + ") + (SELECT count(*) FROM rsvp WHERE event_id = " + id
                + ") + (SELECT count(*) FROM usereventtracking WHERE event_id = " + id + ")"));
    }

    @Test
    void searchLooksAtTitleAndDescriptionAndCombinesWithCategoryAndTag() {
        Api creator = Api.creator();
        String word = Api.unique("Needle");
        long category = creator.createCategory();
        long first = creator.createEvent(Map.of("title", "In the title: " + word));
        long second = creator.createEvent(Map.of("description", "Hidden" + word.toUpperCase() + "here",
                "categoryId", category, "tags", List.of("rare")));

        assertEquals(List.of(second, first), ids("?search=" + word.toLowerCase()));
        assertEquals(List.of(second), ids("?search=" + word + "&category=" + category));
        assertEquals(List.of(second), ids("?search=" + word + "&tag=RARE"));
        assertEquals(List.of(), ids("?search=" + word + "&tag=other"));
    }

    @Test
    void searchTreatsWildcardsAndQuotesAsText() {
        Api creator = Api.creator();
        String word = Api.unique("sale");
        long id = creator.createEvent(Map.of("title", word + " 100% o'clock_!"));

        assertEquals(List.of(id), ids("?search=" + word + "%20100%25"));
        assertEquals(List.of(id), ids("?search=o%27clock_!"));
        assertEquals(List.of(), ids("?search=" + word + "%25clock"));
        assertEquals(List.of(), ids("?search=" + word.substring(0, 10) + "_" + word.substring(11)));
    }

    @Test
    void listsAreDividedIntoPages() {
        Api creator = Api.creator();
        long category = creator.createCategory();
        List<Long> created = IntStream.range(0, 5)
                .mapToObj(i -> creator.createEvent(Map.of("categoryId", category, "tags", List.of("a", "b", "c")))).toList();

        JsonNode second = Api.visitor().get("/categories/" + category + "/events?page=1&size=2").expect(200);

        assertEquals(5, second.get("total").asInt());
        assertEquals(List.of(created.get(2), created.get(1)), ids(second.get("items")));
    }

    @Test
    void similarEventsShareTagsAndTheClosestComeFirst() {
        Api creator = Api.creator();
        String one = Api.unique("t").substring(0, 30);
        String two = Api.unique("u").substring(0, 30);
        long event = creator.createEvent(Map.of("tags", List.of(one, two)));
        long both = creator.createEvent(Map.of("tags", List.of(one, two)));
        long single = creator.createEvent(Map.of("tags", List.of(one)));
        creator.createEvent(Map.of("tags", List.of("unrelated")));

        assertEquals(List.of(both, single), ids(Api.visitor().get("/events/" + event + "/similar").expect(200)));
        long untagged = creator.createEvent(Map.of());
        assertEquals(List.of(), ids(Api.visitor().get("/events/" + untagged + "/similar").expect(200)));
    }

    @Test
    void refusesBadInput() {
        Api creator = Api.creator();
        JsonNode fields = creator.post("/events", Map.of("title", "", "maxCapacity", 0, "tags", List.of(" "))).expect(400)
                .get("fields");
        for (String field : List.of("title", "description", "startsAt", "location", "categoryId", "maxCapacity", "tags")) {
            assertTrue(fields.has(field), field);
        }
        change(creator, "title", "x".repeat(201)).expectError(400, "VALIDATION_FAILED");
        change(creator, "startsAt", "tomorrow").expectError(400, "MALFORMED_REQUEST");
        change(creator, "startsAt", "2020-01-01T10:00").expectError(400, "START_IN_PAST");
        change(creator, "categoryId", 0).expectError(404, "NOT_FOUND");
        Api.visitor().get("/events/top?days=61").expectError(400, "VALIDATION_FAILED");
        Api.visitor().get("/events/0").expectError(404, "NOT_FOUND");
    }

    @Test
    void refusesTextAndDatesTheDatabaseCannotStore() {
        Api creator = Api.creator();
        long event = creator.createEvent(Map.of("maxCapacity", 5));
        // A NUL character, and half of a character that needs two.
        for (String bad : List.of("a\\u0000b", "a\\ud800b")) {
            for (String field : List.of("title", "description", "location", "tags")) {
                Map<String, Object> body = creator.eventBody();
                body.put(field, field.equals("tags") ? List.of("BAD") : "BAD");
                assertRefused(creator.post("/events", withText(body, bad)), field);
            }
            assertRefused(creator.post("/categories", withText(Map.of("name", "BAD", "description", "x"), bad)), "name");
            assertRefused(creator.post("/events/" + event + "/comments", withText(Map.of("text", "BAD"), bad)), "text");
            assertRefused(Api.visitor().post("/events/" + event + "/comments",
                    withText(Map.of("authorName", "BAD", "text", "x"), bad)), "authorName");
            assertRefused(Api.visitor().post("/auth/login",
                    withText(Map.of("email", "BAD", "password", "x"), bad)), "email");
            assertRefused(Api.visitor().post("/auth/login",
                    withText(Map.of("email", "a@example.com", "password", "BAD"), bad)), "password");
        }
        assertRefused(Api.visitor().get("/events?search=a%00b"), "search");
        assertRefused(Api.visitor().get("/events?tag=%00"), "tag");
        assertRefused(change(creator, "startsAt", "+300000-01-01T10:00"), "startsAt");
        assertRefused(change(creator, "startsAt", "+10000-01-01T00:00"), "startsAt");
        change(creator, "startsAt", "9999-12-31T23:59").expect(201);
    }

    private static String withText(Map<String, Object> body, String escaped) {
        try {
            return TestServer.JSON.writeValueAsString(body).replace("BAD", escaped);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void assertRefused(Api.Answer answer, String field) {
        answer.expectError(400, "VALIDATION_FAILED");
        assertTrue(answer.body().get("fields").has(field), field + ": " + answer.body());
    }

    @Test
    void anEventThatHasStartedCanStillBeCorrected() throws Exception {
        Api creator = Api.creator();
        Map<String, Object> body = creator.eventBody();
        long id = creator.post("/events", body).expect(201).get("id").asLong();
        TestServer.shared().sql("UPDATE event SET startsat = '2020-01-01 10:00' WHERE id = " + id);

        body.put("startsAt", "2020-01-01T10:00:00");
        body.put("title", "Corrected");
        assertEquals("Corrected", creator.put("/events/" + id, body).expect(200).get("title").asText());
        assertTrue(Api.visitor().get("/events/" + id).expect(200).get("started").asBoolean());
    }

    private static Api.Answer change(Api creator, String field, Object value) {
        Map<String, Object> body = new HashMap<>(creator.eventBody());
        body.put(field, value);
        return creator.post("/events", body);
    }

    private static List<Long> ids(String query) {
        return ids(Api.visitor().get("/events" + query).expect(200).get("items"));
    }

    private static List<Long> ids(JsonNode events) {
        return StreamSupport.stream(events.spliterator(), false)
                .map(event -> event.get("id").asLong()).toList();
    }
}
