package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Runs nginx with the configuration of the frontend in front of a backend that goes away. */
class ProxyIT {
    private static final String NGINX = "nginxinc/nginx-unprivileged:1.30-alpine";

    @Test
    void answersInsteadOfHangingWhenTheBackendIsGone() throws Exception {
        try (Network network = Network.newNetwork();
             // Any server on port 8080 will do as the backend.
             GenericContainer<?> backend = new GenericContainer<>(NGINX)
                     .withNetwork(network).withNetworkAliases("backend").withExposedPorts(8080);
             GenericContainer<?> proxy = new GenericContainer<>(NGINX)
                     .withNetwork(network).withExposedPorts(8080)
                     .withCopyFileToContainer(MountableFile.forHostPath("../Front/nginx.conf"),
                             "/etc/nginx/conf.d/default.conf")
                     .waitingFor(Wait.forHttp("/"))) {
            backend.start();
            proxy.start();
            assertEquals(404, get(proxy).statusCode());

            // Paused, it accepts connections but never answers.
            backend.getDockerClient().pauseContainerCmd(backend.getContainerId()).exec();
            assertUnavailable(get(proxy));

            backend.stop();
            assertUnavailable(get(proxy));
        }
    }

    private static HttpResponse<String> get(GenericContainer<?> proxy) throws Exception {
        URI uri = URI.create("http://" + proxy.getHost() + ":" + proxy.getMappedPort(8080) + "/api/events");
        try (HttpClient http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(50)).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    private static void assertUnavailable(HttpResponse<String> response) throws Exception {
        assertEquals(503, response.statusCode());
        JsonNode body = TestServer.JSON.readTree(response.body());
        assertEquals("UNAVAILABLE", body.get("code").asText());
    }
}
