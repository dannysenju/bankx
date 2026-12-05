package com.bankx.transfer.account.infrastructure.messaging;

import com.bankx.transfer.account.application.event.ClientEventMessage;
import com.bankx.transfer.account.application.event.ClientEventType;
import com.bankx.transfer.account.application.service.ClientSyncService;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ClientEventListenerTest {

    @Mock
    private ClientSyncService clientSyncService;
    @InjectMocks
    private ClientEventListener listener;

    @Test
    void shouldDelegateEventToSyncService() {
        ClientEventMessage event = new ClientEventMessage("e1", ClientEventType.CLIENT_CREATED, "1061715643",
                "Jose Lema", ClientStatus.ACTIVE, OffsetDateTime.now());

        listener.onClientEvent(event);

        verify(clientSyncService).apply(event);
    }
}
