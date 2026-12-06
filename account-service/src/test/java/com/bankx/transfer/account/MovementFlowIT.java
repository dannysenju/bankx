package com.bankx.transfer.account;

import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import com.bankx.transfer.account.domain.repository.MovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"DB_PASSWORD=provided-by-testcontainers", "RABBITMQ_PASSWORD=provided-by-testcontainers"})
class MovementFlowIT {

    private static final String CLIENT_ID = "1712345678";
    private static final int CONCURRENT_WITHDRAWALS = 10;

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4").withDatabaseName("account_db");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:4-management");

    @Value("${local.server.port}")
    private int port;
    @Value("${app.messaging.customer-exchange}")
    private String customerExchange;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private MovementRepository movementRepository;
    @Autowired
    private ObjectMapper objectMapper;

    private RestClient restClient;

    @BeforeEach
    void setUp() {
        restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                })
                .build();
    }

    @Test
    void shouldSyncClientAndRegisterMovementsWithoutOverdraftUnderConcurrency() throws Exception {
        publishClientCreatedEvent();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(clientRepository.findByClientId(CLIENT_ID))
                        .hasValueSatisfying(client -> assertThat(client.getStatus()).isEqualTo(ClientStatus.ACTIVE)));

        ResponseEntity<String> created = post("/cuentas", """
                {"clientId":"%s","accountType":"SAVINGS","initialBalance":1000,"status":"ACTIVE"}
                """.formatted(CLIENT_ID));
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String accountNumber = json(created).get("accountNumber").asString();
        assertThat(accountNumber).matches("^89\\d{8}$");

        ResponseEntity<String> deposit = post("/movimientos", movement(accountNumber, "DEPOSIT", "200"));
        assertThat(deposit.getStatusCode().value()).isEqualTo(201);
        assertThat(json(deposit).get("toBalanceAfter").decimalValue()).isEqualByComparingTo("1200.00");

        ResponseEntity<String> withdrawal = post("/movimientos", movement(accountNumber, "WITHDRAWAL", "-450"));
        assertThat(withdrawal.getStatusCode().value()).isEqualTo(201);
        assertThat(json(withdrawal).get("fromBalanceAfter").decimalValue()).isEqualByComparingTo("750.00");

        ResponseEntity<String> overdraft = post("/movimientos", movement(accountNumber, "WITHDRAWAL", "-800"));
        assertThat(overdraft.getStatusCode().value()).isEqualTo(422);
        assertThat(json(overdraft).get("code").asString()).isEqualTo("ACC-2001");
        assertThat(json(overdraft).get("message").asString()).isEqualTo("Saldo no disponible");

        List<Integer> statuses = withdrawConcurrently(accountNumber, "-100");
        assertThat(statuses).filteredOn(status -> status == 201).hasSize(7);
        assertThat(statuses).filteredOn(status -> status == 422).hasSize(3);

        Account account = accountRepository.findByAccountNumber(accountNumber).orElseThrow();
        assertThat(account.getAvailableBalance()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(movementRepository.findByAccountNumber(accountNumber, PageRequest.of(0, 50)).getTotalElements())
                .isEqualTo(9);
    }

    private void publishClientCreatedEvent() {
        String payload = """
                {"eventId":"it-event-1","eventType":"CLIENT_CREATED","clientId":"%s","name":"Integration Client",
                 "status":"ACTIVE","occurredAt":"2026-01-15T10:00:00Z"}
                """.formatted(CLIENT_ID);
        rabbitTemplate.send(customerExchange, "customer.created",
                MessageBuilder.withBody(payload.getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .build());
    }

    private List<Integer> withdrawConcurrently(String accountNumber, String amount) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_WITHDRAWALS)) {
            for (int i = 0; i < CONCURRENT_WITHDRAWALS; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return post("/movimientos", movement(accountNumber, "WITHDRAWAL", amount)).getStatusCode().value();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get());
            }
            return statuses;
        }
    }

    private String movement(String accountNumber, String type, String amount) {
        return """
                {"accountNumber":"%s","movementType":"%s","amount":%s}
                """.formatted(accountNumber, type, amount);
    }

    private ResponseEntity<String> post(String path, String body) {
        return restClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(String.class);
    }

    private JsonNode json(ResponseEntity<String> response) {
        return objectMapper.readTree(response.getBody());
    }
}
