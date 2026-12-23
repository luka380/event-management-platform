package com.example.eventplatform.it;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.UUID;

/** The real image with its own throwaway PostgreSQL and Redis. Testcontainers removes all three at the end. */
class TestServer implements AutoCloseable {
    static final String ADMIN_EMAIL = "admin@example.com";
    /** Exists only inside the containers of this run. */
    static final String ADMIN_PASSWORD = UUID.randomUUID().toString();
    private static final String INTERNAL_PASSWORD = UUID.randomUUID().toString();

    private static TestServer shared;

    final Network network = Network.newNetwork();
    final PostgreSQLContainer database = new PostgreSQLContainer("postgres:18-alpine")
            .withNetwork(network).withNetworkAliases("db").withPassword(INTERNAL_PASSWORD);
    final GenericContainer<?> redis = new GenericContainer<>("redis:8.2-alpine")
            .withNetwork(network).withNetworkAliases("redis")
            .withCommand("redis-server", "--requirepass", INTERNAL_PASSWORD).withExposedPorts(6379);
    final GenericContainer<?> backend = new GenericContainer<>(System.getProperty("test.image"))
            .withNetwork(network).withExposedPorts(8080)
            .withEnv("DB_HOST", "db").withEnv("DB_NAME", database.getDatabaseName())
            .withEnv("DB_USER", database.getUsername()).withEnv("DB_PASSWORD", INTERNAL_PASSWORD)
            .withEnv("REDIS_HOST", "redis").withEnv("REDIS_PASSWORD", INTERNAL_PASSWORD)
            .withEnv("JWT_SECRET", UUID.randomUUID().toString())
            .withEnv("ADMIN_EMAIL", ADMIN_EMAIL).withEnv("ADMIN_PASSWORD", ADMIN_PASSWORD)
            .withEnv("COOKIE_SECURE", "false")
            .waitingFor(Wait.forHttp("/api/health").forStatusCode(204))
            .withStartupTimeout(Duration.ofMinutes(4));

    /** One server for all tests that do not need a special one. */
    static synchronized TestServer shared() {
        if (shared == null) {
            shared = new TestServer();
            shared.startStorage();
            shared.backend.start();
        }
        return shared;
    }

    void startStorage() {
        database.start();
        redis.start();
    }

    String url() {
        return "http://" + backend.getHost() + ":" + backend.getMappedPort(8080) + "/api";
    }

    String redis(String... command) throws Exception {
        String[] full = new String[command.length + 4];
        System.arraycopy(new String[]{"redis-cli", "--no-auth-warning", "-a", INTERNAL_PASSWORD}, 0, full, 0, 4);
        System.arraycopy(command, 0, full, 4, command.length);
        return redis.execInContainer(full).getStdout().strip();
    }

    Connection connect() throws SQLException {
        return DriverManager.getConnection(database.getJdbcUrl(), database.getUsername(), database.getPassword());
    }

    void sql(String statements) throws SQLException {
        try (var connection = connect(); var statement = connection.createStatement()) {
            statement.execute(statements);
        }
    }

    /** The first column of the first row. */
    String sqlValue(String query) throws SQLException {
        try (var connection = connect(); var statement = connection.createStatement();
             ResultSet result = statement.executeQuery(query)) {
            return result.next() ? result.getString(1) : null;
        }
    }

    @Override
    public void close() {
        backend.stop();
        redis.stop();
        database.stop();
        network.close();
    }

    static final ObjectMapper JSON = new ObjectMapper();
}
