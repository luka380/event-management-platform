package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryIT {
    @Test
    void isCreatedRenamedListedAndDeleted() {
        Api creator = Api.creator();
        String name = Api.unique("Music");
        long id = creator.post("/categories", Map.of("name", " " + name + " ", "description", "Concerts")).expect(201)
                .get("id").asLong();
        assertEquals(name, Api.visitor().get("/categories/" + id).expect(200).get("name").asText());

        creator.put("/categories/" + id, Map.of("name", name.toUpperCase(), "description", "Changed")).expect(200);
        JsonNode changed = Api.visitor().get("/categories/" + id).expect(200);
        assertEquals(name.toUpperCase(), changed.get("name").asText());
        assertEquals("Changed", changed.get("description").asText());

        JsonNode page = Api.visitor().get("/categories?size=100").expect(200);
        assertTrue(page.get("total").asInt() >= 1);
        assertTrue(page.get("items").findValuesAsText("name").contains(name.toUpperCase()));

        creator.delete("/categories/" + id).expect(204);
        Api.visitor().get("/categories/" + id).expectError(404, "NOT_FOUND");
        creator.delete("/categories/" + id).expectError(404, "NOT_FOUND");
    }

    @Test
    void namesAreUniqueRegardlessOfCase() {
        Api creator = Api.creator();
        String name = Api.unique("Sport");
        creator.post("/categories", Map.of("name", name, "description", "x")).expect(201);
        long other = creator.createCategory();

        creator.post("/categories", Map.of("name", name.toLowerCase(), "description", "x"))
                .expectError(409, "CATEGORY_NAME_TAKEN");
        creator.put("/categories/" + other, Map.of("name", name, "description", "x"))
                .expectError(409, "CATEGORY_NAME_TAKEN");
    }

    @Test
    void cannotBeDeletedWhileItHasEvents() {
        Api creator = Api.creator();
        long category = creator.createCategory();
        long event = creator.createEvent(Map.of("categoryId", category));

        creator.delete("/categories/" + category).expectError(409, "CATEGORY_IN_USE");
        assertEquals(1, Api.visitor().get("/categories/" + category + "/events").expect(200).get("total").asInt());

        creator.delete("/events/" + event).expect(204);
        creator.delete("/categories/" + category).expect(204);
    }

    @Test
    void refusesBadInput() {
        Api creator = Api.creator();
        JsonNode error = creator.post("/categories", Map.of("name", " ", "description", "x".repeat(1001))).expect(400);
        assertTrue(error.get("fields").has("name") && error.get("fields").has("description"));
        Api.visitor().get("/categories?size=101").expectError(400, "VALIDATION_FAILED");
        Api.visitor().get("/categories?page=-1").expectError(400, "VALIDATION_FAILED");
        Api.visitor().get("/categories/0/events").expectError(404, "NOT_FOUND");
    }
}
