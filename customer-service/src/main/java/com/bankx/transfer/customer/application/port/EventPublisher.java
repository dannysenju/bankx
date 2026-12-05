package com.bankx.transfer.customer.application.port;

public interface EventPublisher {

    void publish(String routingKey, String eventId, String payload);
}
