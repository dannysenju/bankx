package com.bankx.transfer.account.infrastructure.messaging;

import com.bankx.transfer.account.application.event.ClientEventMessage;
import com.bankx.transfer.account.application.service.ClientSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClientEventListener {

    private final ClientSyncService clientSyncService;

    @RabbitListener(queues = "${app.messaging.customer-events-queue}")
    public void onClientEvent(ClientEventMessage event) {
        clientSyncService.apply(event);
    }
}
