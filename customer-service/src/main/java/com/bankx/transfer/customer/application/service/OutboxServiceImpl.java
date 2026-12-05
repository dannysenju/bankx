package com.bankx.transfer.customer.application.service;

import com.bankx.transfer.customer.application.event.ClientEventMessage;
import com.bankx.transfer.customer.application.event.ClientEventType;
import com.bankx.transfer.customer.application.port.EventPublisher;
import com.bankx.transfer.customer.domain.entity.Client;
import com.bankx.transfer.customer.domain.entity.OutboxEvent;
import com.bankx.transfer.customer.domain.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Default implementation of {@link OutboxService}. Pending events are locked with
 * {@code FOR UPDATE SKIP LOCKED}, so several instances can relay events without publishing duplicates.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxServiceImpl implements OutboxService {

    private static final int MAX_ERROR_LENGTH = 500;
    private final OutboxEventRepository outboxEventRepository;
    private final EventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(ClientEventType eventType, Client client) {
        String eventId = UUID.randomUUID().toString();
        ClientEventMessage message = new ClientEventMessage(eventId, eventType, client.getClientId(),
                client.getName(), client.getStatus(), OffsetDateTime.now(clock));
        OutboxEvent event = new OutboxEvent();

        event.setEventId(eventId);
        event.setAggregateId(client.getClientId());
        event.setEventType(eventType.name());
        event.setPayload(objectMapper.writeValueAsString(message));
        outboxEventRepository.save(event);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public int publishPending(int batchSize) {
        List<OutboxEvent> events = outboxEventRepository.findPendingForUpdate(batchSize);
        int published = 0;

        for (OutboxEvent event : events) {
            try {
                ClientEventType type = ClientEventType.valueOf(event.getEventType());

                eventPublisher.publish(type.getRoutingKey(), event.getEventId(), event.getPayload());
                event.setPublishedAt(LocalDateTime.now(clock));
                event.setLastError(null);
                published++;
            } catch (RuntimeException exception) {
                event.setAttempts(event.getAttempts() + 1);
                event.setLastError(truncate(exception.getMessage()));
                log.warn("Outbox event {} could not be published, attempt {}", event.getEventId(), (Object) event.getAttempts(), exception);
                break;
            }
        }

        return published;
    }

    private String truncate(String message) {
        if (message == null) {
            return "Unknown error";
        }

        return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
    }
}
