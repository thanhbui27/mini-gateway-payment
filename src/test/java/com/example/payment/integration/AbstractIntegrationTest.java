package com.example.payment.integration;

import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Base class that boots the full Spring context against a real PostgreSQL
 * container.
 *
 * The container is started manually (not via the @Testcontainers extension) and
 * only when a Docker daemon is available, so that {@code mvn test} on a machine
 * without Docker skips these tests instead of failing.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    static final boolean DOCKER_AVAILABLE = isDockerAvailable();

    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("payment_db")
                    .withUsername("payment")
                    .withPassword("payment");

    static {
        if (DOCKER_AVAILABLE) {
            POSTGRES.start();
        }
    }

    private static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @BeforeAll
    static void requireDocker() {
        assumeTrue(DOCKER_AVAILABLE, "Docker is not available - skipping integration tests");
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        if (DOCKER_AVAILABLE) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
        }
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.data.redis.host", () -> "localhost");
        registry.add("app.jwt.secret", () -> "test-secret-key-that-is-long-enough-for-hmac-sha256-signing");
        // Effectively disable the webhook retry scheduler during tests.
        registry.add("app.webhook.retry-interval-ms", () -> "3600000");
    }
}
