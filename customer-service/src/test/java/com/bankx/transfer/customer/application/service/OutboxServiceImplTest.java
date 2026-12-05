package com.bankx.transfer.customer.application.service;

import com.bankx.transfer.customer.application.event.ClientEventType;
import com.bankx.transfer.customer.application.port.EventPublisher;
import com.bankx.transfer.customer.domain.entity.Client;
import com.bankx.transfer.customer.domain.entity.OutboxEvent;
import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.repository.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private EventPublisher eventPublisher;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private OutboxServiceImpl outboxService;

    @BeforeEach
    void setUp() {
        outboxService = new OutboxServiceImpl(outboxEventRepository, eventPublisher, objectMapper,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldStoreEventWithClientPayload() {
        Client client = new Client();

        client.setClientId("1061715643");
        client.setName("Jose Lema");
        client.setStatus(ClientStatus.ACTIVE);

        outboxService.record(ClientEventType.CLIENT_CREATED, client);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);

        verify(outboxEventRepository).save(captor.capture());
        OutboxEvent event = captor.getValue();
        JsonNode payload = objectMapper.readTree(event.getPayload());
        assertThat(event.getAggregateId()).isEqualTo("1061715643");
        assertThat(event.getEventType()).isEqualTo("CLIENT_CREATED");
        assertThat(payload.get("eventId").asString()).isEqualTo(event.getEventId());
        assertThat(payload.get("clientId").asString()).isEqualTo("1061715643");
        assertThat(payload.get("name").asString()).isEqualTo("Jose Lema");
        assertThat(payload.get("status").asString()).isEqualTo("ACTIVE");
        assertThat(payload.get("eventType").asString()).isEqualTo("CLIENT_CREATED");
    }

    @Test
    void shouldPublishPendingEventsAndMarkThemPublished() {
        OutboxEvent first = pending("e1", ClientEventType.CLIENT_CREATED);
        OutboxEvent second = pending("e2", ClientEventType.CLIENT_DELETED);

        when(outboxEventRepository.findPendingForUpdate(10)).thenReturn(List.of(first, second));

        int published = outboxService.publishPending(10);

        assertThat(published).isEqualTo(2);
        verify(eventPublisher).publish("customer.created", "e1", "{}");
        verify(eventPublisher).publish("customer.deleted", "e2", "{}");
        assertThat(first.getPublishedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        assertThat(second.getPublishedAt()).isNotNull();
    }

    @Test
    void shouldStopAtFirstFailureAndRecordAttempt() {
        OutboxEvent first = pending("e1", ClientEventType.CLIENT_CREATED);
        OutboxEvent second = pending("e2", ClientEventType.CLIENT_UPDATED);

        when(outboxEventRepository.findPendingForUpdate(10)).thenReturn(List.of(first, second));
        doThrow(new IllegalStateException("broker down"))
                .when(eventPublisher).publish(eq("customer.created"), eq("e1"), anyString());

        int published = outboxService.publishPending(10);

        assertThat(published).isZero();
        assertThat(first.getPublishedAt()).isNull();
        assertThat(first.getAttempts()).isEqualTo(1);
        assertThat(first.getLastError()).isEqualTo("broker down");
        verify(eventPublisher, never()).publish(eq("customer.updated"), eq("e2"), anyString());
    }

    @Test
    void shouldTruncateLongErrorMessages() {
        OutboxEvent event = pending("e1", ClientEventType.CLIENT_CREATED);

        when(outboxEventRepository.findPendingForUpdate(1)).thenReturn(List.of(event));
        doThrow(new IllegalStateException("x".repeat(600)))
                .when(eventPublisher).publish(anyString(), anyString(), anyString());

        outboxService.publishPending(1);

        assertThat(event.getLastError()).hasSize(500);
    }

    private OutboxEvent pending(String eventId, ClientEventType type) {
        OutboxEvent event = new OutboxEvent();

        event.setEventId(eventId);
        event.setEventType(type.name());
        event.setPayload("{}");
        return event;
    }
}
