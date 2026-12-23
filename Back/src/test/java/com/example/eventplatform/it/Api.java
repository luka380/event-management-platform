package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** One browser: sends requests and keeps its own cookies. */
class Api {
    static final String PASSWORD = "a password for tests";

    record Answer(int status, JsonNode body, HttpResponse<String> response) {
        /** Checks the status and returns the body. */
        JsonNode expect(int expected) {
            assertEquals(expected, status, () -> response.request().uri() + " answered " + response.body());
            return body;
        }

        void expectError(int expected, String code) {
            assertEquals(code, expect(expected).get("code").asText());
        }
    }

    private final TestServer server;
    final CookieManager cookies = new CookieManager();
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

    Api(TestServer server) {
        this.server = server;
    }

    static Api visitor() {
        return new Api(TestServer.shared());
    }

    static Api admin() {
        Api api = visitor();
        api.login(TestServer.ADMIN_EMAIL, TestServer.ADMIN_PASSWORD).expect(200);
        return api;
    }

    /** A new event creator, logged in. */
    static Api creator() {
        String email = createUser("EVENT_CREATOR").get("email").asText();
        Api api = visitor();
        api.login(email, PASSWORD).expect(200);
        return api;
    }

    static JsonNode createUser(String type) {
        return admin().post("/users", user(unique("user") + "@example.com", type)).expect(201);
    }

    static Map<String, Object> user(String email, String type) {
        return Map.of("email", email, "firstName", "Test", "lastName", "User", "userType", type, "password", PASSWORD);
    }

    static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    Answer login(String email, String password) {
        return post("/auth/login", Map.of("email", email, "password", password));
    }

    long createCategory() {
        return post("/categories", Map.of("name", unique("category"), "description", "For tests")).expect(201)
                .get("id").asLong();
    }

    /** A valid event in a new category, to be adjusted by the caller. */
    Map<String, Object> eventBody() {
        Map<String, Object> event = new HashMap<>();
        event.put("title", unique("event"));
        event.put("description", "For tests");
        event.put("startsAt", LocalDateTime.now().plusDays(10).withNano(0).toString());
        event.put("location", "Nowhere");
        event.put("categoryId", createCategory());
        event.put("tags", List.of());
        return event;
    }

    long createEvent(Map<String, Object> changes) {
        Map<String, Object> event = eventBody();
        event.putAll(changes);
        return post("/events", event).expect(201).get("id").asLong();
    }

    Answer get(String path) {
        return send("GET", path, null);
    }

    Answer post(String path, Object body) {
        return send("POST", path, body);
    }

    Answer put(String path, Object body) {
        return send("PUT", path, body);
    }

    Answer delete(String path) {
        return send("DELETE", path, null);
    }

    Answer send(String method, String path, Object body) {
        try {
            String json = body == null ? "" : body instanceof String text ? text
                    : TestServer.JSON.writeValueAsString(body);
            HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(server.url() + path))
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json))
                    .build(), HttpResponse.BodyHandlers.ofString());
            return new Answer(response.statusCode(), TestServer.JSON.readTree(response.body()), response);
        } catch (IOException e) {
            throw new AssertionError(method + " " + path, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
