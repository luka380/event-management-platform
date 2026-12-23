package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommentIT {
    @Test
    void visitorsCommentUnderANameAndTheNewestComeFirst() {
        long event = Api.creator().createEvent(Map.of());
        String path = "/events/" + event + "/comments";
        String markup = "<script>alert('x')</script>";
        for (String text : new String[]{"one", "two", markup}) {
            Api.visitor().post(path, Map.of("authorName", "Mina", "text", text)).expect(201);
        }

        JsonNode page = Api.visitor().get(path + "?size=2").expect(200);

        assertEquals(3, page.get("total").asInt());
        assertEquals(2, page.get("items").size());
        // Stored as written. The frontend shows it as text.
        assertEquals(markup, page.get("items").get(0).get("text").asText());
        assertEquals("Mina", page.get("items").get(0).get("authorName").asText());
        assertEquals("two", page.get("items").get(1).get("text").asText());
    }

    @Test
    void loggedInUsersCommentUnderTheirOwnName() {
        Api creator = Api.creator();
        long event = creator.createEvent(Map.of());

        assertEquals("Test User", creator.post("/events/" + event + "/comments",
                Map.of("authorName", "Somebody Else", "text", "Hi")).expect(201).get("authorName").asText());
    }

    @Test
    void refusesBadInput() {
        long event = Api.creator().createEvent(Map.of());
        String path = "/events/" + event + "/comments";
        Api visitor = Api.visitor();
        assertTrue(visitor.post(path, Map.of("text", "Hi")).expect(400).get("fields").has("authorName"));
        assertTrue(visitor.post(path, Map.of("authorName", "A", "text", " ")).expect(400).get("fields").has("text"));
        visitor.post(path, Map.of("authorName", "A", "text", "x".repeat(2001))).expectError(400, "VALIDATION_FAILED");
        visitor.post("/events/0/comments", Map.of("authorName", "A", "text", "B")).expectError(404, "NOT_FOUND");
        visitor.get("/events/0/comments").expectError(404, "NOT_FOUND");
    }
}
