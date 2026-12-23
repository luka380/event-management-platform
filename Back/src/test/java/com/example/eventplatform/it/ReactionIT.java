package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactionIT {
    @Test
    void everyVisitorCountsOnceAsAView() {
        long event = Api.creator().createEvent(Map.of());
        Api first = Api.visitor();
        first.post("/events/" + event + "/view", null).expect(204);
        first.post("/events/" + event + "/view", null).expect(204);
        assertStats(event, 1, 0, 0);

        Api.visitor().post("/events/" + event + "/view", null).expect(204);
        assertStats(event, 2, 0, 0);
    }

    @Test
    void readingDoesNotCreateVisitorsOrViews() throws Exception {
        long event = Api.creator().createEvent(Map.of());
        String before = TestServer.shared().sqlValue("SELECT count(*) FROM baseuser");
        Api visitor = Api.visitor();
        visitor.get("/events").expect(200);
        visitor.get("/events/" + event).expect(200);
        visitor.get("/auth").expect(200);

        assertEquals(before, TestServer.shared().sqlValue("SELECT count(*) FROM baseuser"));
        assertTrue(visitor.cookies.getCookieStore().getCookies().isEmpty());
        assertStats(event, 0, 0, 0);
    }

    @Test
    void aReactionCanBeChangedAndTakenBack() {
        long event = Api.creator().createEvent(Map.of());
        String path = "/events/" + event + "/reaction";
        Api visitor = Api.visitor();

        visitor.put(path, Map.of("reaction", "LIKE")).expect(200);
        visitor.put(path, Map.of("reaction", "LIKE")).expect(200);
        assertStats(event, 1, 1, 0);
        assertEquals("LIKE", visitor.get("/events/" + event).expect(200).get("myReaction").asText());
        assertEquals("NO_ACTION", Api.visitor().get("/events/" + event).expect(200).get("myReaction").asText());

        visitor.put(path, Map.of("reaction", "DISLIKE")).expect(200);
        assertStats(event, 1, 0, 1);
        visitor.put(path, Map.of("reaction", "NO_ACTION")).expect(200);
        assertStats(event, 1, 0, 0);

        visitor.put(path, Map.of("reaction", "LOVE")).expectError(400, "MALFORMED_REQUEST");
        visitor.put(path, Map.of()).expectError(400, "VALIDATION_FAILED");
        visitor.put("/events/0/reaction", Map.of("reaction", "LIKE")).expectError(404, "NOT_FOUND");
    }

    @Test
    void simultaneousReactionsAreAllCounted() {
        long event = Api.creator().createEvent(Map.of());
        IntStream.range(0, 20).parallel().forEach(i ->
                Api.visitor().put("/events/" + event + "/reaction", Map.of("reaction", "LIKE")).expect(200));

        assertStats(event, 20, 20, 0);
    }

    @Test
    void rankingsPutTheMostViewedAndTheMostReactedFirst() throws Exception {
        Api creator = Api.creator();
        long old = creator.createEvent(Map.of());
        long popular = creator.createEvent(Map.of());
        IntStream.range(0, 30).parallel().forEach(i -> {
            Api visitor = Api.visitor();
            visitor.put("/events/" + popular + "/reaction", Map.of("reaction", i % 2 == 0 ? "LIKE" : "DISLIKE")).expect(200);
            visitor.put("/events/" + old + "/reaction", Map.of("reaction", "NO_ACTION")).expect(200);
        });
        Api.visitor().put("/events/" + old + "/reaction", Map.of("reaction", "NO_ACTION")).expect(200);

        assertRanked("/events/top", old, 31);
        assertRanked("/events/most-reacted", popular, 30);

        // Only views within the period count.
        TestServer.shared().sql("UPDATE usereventtracking SET viewedat = now() - interval '40 days' WHERE event_id = " + old);
        TestServer.shared().redis("DEL", "event-platform:rankings");
        assertRanked("/events/top?days=30", popular, 30);
        assertRanked("/events/top?days=60", old, 31);

        creator.delete("/events/" + popular).expect(204);
        creator.delete("/events/" + old).expect(204);
        assertTrue(Api.visitor().get("/events/top").expect(200).size() <= 10);
    }

    @Test
    void commentsAreLikedOncePerVisitor() {
        long event = Api.creator().createEvent(Map.of());
        long comment = Api.visitor().post("/events/" + event + "/comments", Map.of("authorName", "A", "text", "B"))
                .expect(201).get("id").asLong();
        String path = "/comments/" + comment + "/reaction";
        Api visitor = Api.visitor();
        visitor.put(path, Map.of("reaction", "LIKE")).expect(200);
        JsonNode counts = visitor.put(path, Map.of("reaction", "DISLIKE")).expect(200);
        assertEquals("{\"likes\":0,\"dislikes\":1,\"myReaction\":\"DISLIKE\"}", counts.toString());
        Api.visitor().put(path, Map.of("reaction", "LIKE")).expect(200);

        JsonNode listed = visitor.get("/events/" + event + "/comments").expect(200).get("items").get(0);
        assertEquals(1, listed.get("likes").asInt());
        assertEquals(1, listed.get("dislikes").asInt());
        assertEquals("DISLIKE", listed.get("myReaction").asText());
        visitor.put("/comments/0/reaction", Map.of("reaction", "LIKE")).expectError(404, "NOT_FOUND");
    }

    private static void assertRanked(String path, long event, int count) {
        JsonNode first = Api.visitor().get(path).expect(200).get(0);
        assertEquals(event, first.get("event").get("id").asLong());
        assertEquals(count, first.get("count").asInt());
    }

    private static void assertStats(long event, int views, int likes, int dislikes) {
        assertEquals("{\"views\":%d,\"likes\":%d,\"dislikes\":%d}".formatted(views, likes, dislikes),
                Api.visitor().get("/events/" + event).expect(200).get("stats").toString());
    }
}
