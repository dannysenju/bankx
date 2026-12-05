package com.bankx.transfer.customer.application.event;

import com.bankx.transfer.customer.domain.enums.ClientStatus;

import java.time.OffsetDateTime;

public record ClientEventMessage(
        String eventId,
        ClientEventType eventType,
        String clientId,
        String name,
        ClientStatus status,
        OffsetDateTime occurredAt) {
}
