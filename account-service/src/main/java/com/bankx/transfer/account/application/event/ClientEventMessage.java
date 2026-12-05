package com.bankx.transfer.account.application.event;

import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClientEventMessage(
        String eventId,
        ClientEventType eventType,
        String clientId,
        String name,
        ClientStatus status,
        OffsetDateTime occurredAt) {
}
