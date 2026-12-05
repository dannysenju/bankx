package com.bankx.transfer.customer.infrastructure.messaging;

import com.bankx.transfer.customer.application.port.EventPublisher;
import com.bankx.transfer.customer.infrastructure.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@RequiredArgsConstructor
public class RabbitMqEventPublisher implements EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final MessagingProperties properties;

    @Override
    public void publish(String routingKey, String eventId, String payload) {
        Message message = MessageBuilder.withBody(payload.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setMessageId(eventId)
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        CorrelationData correlation = new CorrelationData(eventId);

        rabbitTemplate.send(properties.customerExchange(), routingKey, message, correlation);
        awaitConfirmation(correlation, eventId);
    }

    private void awaitConfirmation(CorrelationData correlation, String eventId) {
        try {
            CorrelationData.Confirm confirm = correlation.getFuture()
                    .get(properties.confirmTimeout().toMillis(), TimeUnit.MILLISECONDS);

            if (!confirm.ack()) {
                throw new EventPublishException("Broker rejected event " + eventId + ": " + confirm.reason());
            }

            if (correlation.getReturned() != null) {
                throw new EventPublishException("Event " + eventId + " was not routed to any queue");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new EventPublishException("Interrupted while publishing event " + eventId, exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new EventPublishException("No confirmation received for event " + eventId, exception);
        }
    }
}
