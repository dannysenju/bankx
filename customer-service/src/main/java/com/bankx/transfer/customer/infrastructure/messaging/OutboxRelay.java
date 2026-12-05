package com.bankx.transfer.customer.infrastructure.messaging;

import com.bankx.transfer.customer.application.service.OutboxService;
import com.bankx.transfer.customer.infrastructure.config.OutboxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxService outboxService;
    private final OutboxProperties properties;

    @Scheduled(fixedDelayString = "${app.outbox.publish-interval}")
    public void relay() {
        try {
            int published = outboxService.publishPending(properties.batchSize());

            if (published > 0) {
                log.debug("Published {} outbox events", published);
            }
        } catch (RuntimeException exception) {
            log.warn("Outbox relay run failed", exception);
        }
    }
}
