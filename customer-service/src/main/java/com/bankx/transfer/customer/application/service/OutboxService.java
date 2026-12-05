package com.bankx.transfer.customer.application.service;

import com.bankx.transfer.customer.application.event.ClientEventType;
import com.bankx.transfer.customer.domain.entity.Client;

/**
 * Transactional outbox for client events. Events are stored with the business change and relayed
 * to the message broker afterwards, so no event is lost when the broker is unavailable.
 */
public interface OutboxService {

    /**
     * Stores a client event in the outbox. Must be called inside the transaction that changes the client.
     *
     * @param eventType the kind of change
     * @param client    the client after the change
     */
    void record(ClientEventType eventType, Client client);

    /**
     * Publishes pending events in creation order and marks them as published. Stops at the first
     * failure to preserve ordering; the failed event is retried in the next run.
     *
     * @param batchSize maximum number of events to publish
     * @return number of events published
     */
    int publishPending(int batchSize);
}
