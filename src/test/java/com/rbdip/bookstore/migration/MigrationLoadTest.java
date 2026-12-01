package com.rbdip.bookstore.migration;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.CreateOrderRequest;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@DirtiesContext
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.flyway.target=4")
class MigrationLoadTest {

    private static final int READERS = 2;

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("bookstore_load")
            .withUsername("bookstore")
            .withPassword("bookstore");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void apiRemainsAvailableDuringContractMigration() throws Exception {

        Long productId = jdbcTemplate.queryForObject(
                """
                        INSERT INTO products (name, price)
                        VALUES ('Clean Code', 35.00)
                        RETURNING id
                        """,
                Long.class);

        createOrder("Ivan Petrov", productId);

        AtomicBoolean running = new AtomicBoolean(true);
        CountDownLatch ready = new CountDownLatch(READERS);
        ExecutorService pool = Executors.newFixedThreadPool(READERS);

        try {
            List<Future<Integer>> readers = List.of(
                    pool.submit(() -> readOrders(running, ready)),
                    pool.submit(() -> readOrders(running, ready)));

            try {
                assertThat(ready.await(10, TimeUnit.SECONDS))
                        .isTrue();

                Flyway.configure()
                        .dataSource(dataSource)
                        .locations("classpath:db/migration")
                        .target("5")
                        .load()
                        .migrate();

                assertOrdersAvailable();

            } finally {
                running.set(false);
            }

            int successfulRequests = 0;

            for (Future<Integer> reader : readers) {
                successfulRequests += reader.get(15, TimeUnit.SECONDS);
            }

            assertThat(successfulRequests)
                    .isGreaterThanOrEqualTo(READERS);

            System.out.println(
                    "Successful background requests: "
                            + successfulRequests);

        } finally {
            running.set(false);
            pool.shutdownNow();
        }

        List<String> columns = jdbcTemplate.queryForList(
                """
                        SELECT column_name
                        FROM information_schema.columns
                        WHERE table_schema = 'public'
                          AND table_name = 'customers'
                        """,
                String.class);

        assertThat(columns)
                .contains("first_name", "last_name")
                .doesNotContain("full_name");

        createOrder("Anna Sidorova", productId);

        assertOrdersAvailable();
    }

    private int readOrders(
            AtomicBoolean running,
            CountDownLatch ready) {

        int successfulRequests = 0;

        while (running.get()) {
            assertOrdersAvailable();
            successfulRequests++;

            if (successfulRequests == 1) {
                ready.countDown();
            }
        }

        return successfulRequests;
    }

    private void assertOrdersAvailable() {
        ResponseEntity<String> response = restTemplate.getForEntity("/orders", String.class);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.OK);

        assertThat(response.getBody())
                .contains("Ivan Petrov");
    }

    private void createOrder(String fullName, Long productId) {
        CreateOrderRequest request = new CreateOrderRequest(
                fullName,
                "Test address",
                null,
                "regular",
                null,
                List.of(new CreateOrderRequest.Item(productId, 1)));

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/orders", request, String.class);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }
}
