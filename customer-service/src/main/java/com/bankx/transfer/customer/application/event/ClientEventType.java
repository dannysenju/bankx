package com.bankx.transfer.customer.application.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ClientEventType {
    CLIENT_CREATED("customer.created"),
    CLIENT_UPDATED("customer.updated"),
    CLIENT_DELETED("customer.deleted");

    private final String routingKey;
}
