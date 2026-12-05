package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.event.ClientEventMessage;

/**
 * Keeps the local copy of clients in sync with the customer service.
 */
public interface ClientSyncService {

    /**
     * Applies a client event. Creates or updates the local client, and deactivates its active accounts
     * when the client becomes inactive. Applying the same event more than once gives the same result.
     *
     * @param event the client event received from the customer service
     */
    void apply(ClientEventMessage event);
}
