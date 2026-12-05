package com.bankx.transfer.account.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.messaging")
public record MessagingProperties(
        @NotBlank String customerExchange,
        @NotBlank String customerEventsQueue,
        @NotBlank String customerEventsRoutingKey,
        @NotBlank String deadLetterExchange,
        @NotBlank String customerEventsDeadLetterQueue) {
}
