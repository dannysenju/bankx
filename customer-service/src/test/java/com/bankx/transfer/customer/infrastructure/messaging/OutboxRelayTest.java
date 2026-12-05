package com.bankx.transfer.customer.infrastructure.messaging;

import com.bankx.transfer.customer.application.service.OutboxService;
import com.bankx.transfer.customer.infrastructure.config.OutboxProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock
    private OutboxService outboxService;

    @Test
    void shouldPublishPendingEventsWithConfiguredBatchSize() {
        OutboxRelay relay = new OutboxRelay(outboxService, new OutboxProperties(50, Duration.ofSeconds(2)));

        relay.relay();

        verify(outboxService).publishPending(50);
    }

    @Test
    void shouldNotPropagateFailures() {
        OutboxRelay relay = new OutboxRelay(outboxService, new OutboxProperties(50, Duration.ofSeconds(2)));

        when(outboxService.publishPending(50)).thenThrow(new IllegalStateException("database down"));

        assertThatCode(relay::relay).doesNotThrowAnyException();
    }
}
