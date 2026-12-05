package com.bankx.transfer.customer.infrastructure.messaging;

import com.bankx.transfer.customer.infrastructure.config.MessagingProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RabbitMqEventPublisherTest {

    private static final String EXCHANGE = "transfer.customer.events";

    @Mock
    private RabbitTemplate rabbitTemplate;
    private RabbitMqEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new RabbitMqEventPublisher(rabbitTemplate,
                new MessagingProperties(EXCHANGE, Duration.ofMillis(200)));
    }

    @Test
    void shouldSendPersistentJsonMessageAndWaitForAck() {
        brokerResponds(correlation -> correlation.getFuture().complete(new CorrelationData.Confirm(true, null)));

        publisher.publish("customer.created", "e1", "{\"clientId\":\"1\"}");

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);

        verify(rabbitTemplate).send(eq(EXCHANGE), eq("customer.created"), captor.capture(), any(CorrelationData.class));
        MessageProperties properties = captor.getValue().getMessageProperties();
        assertThat(new String(captor.getValue().getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"clientId\":\"1\"}");
        assertThat(properties.getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        assertThat(properties.getMessageId()).isEqualTo("e1");
        assertThat(properties.getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
    }

    @Test
    void shouldFailWhenBrokerRejectsMessage() {
        brokerResponds(correlation -> correlation.getFuture().complete(new CorrelationData.Confirm(false, "nack")));

        assertThatThrownBy(() -> publisher.publish("customer.created", "e1", "{}"))
                .isInstanceOf(EventPublishException.class)
                .hasMessageContaining("rejected");
    }

    @Test
    void shouldFailWhenMessageIsNotRouted() {
        brokerResponds(correlation -> {
            correlation.setReturned(new ReturnedMessage(new Message(new byte[0]), 312, "NO_ROUTE", EXCHANGE, "rk"));
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
        });

        assertThatThrownBy(() -> publisher.publish("customer.created", "e1", "{}"))
                .isInstanceOf(EventPublishException.class)
                .hasMessageContaining("not routed");
    }

    @Test
    void shouldFailWhenConfirmationTimesOut() {
        brokerResponds(_ -> {
        });

        assertThatThrownBy(() -> publisher.publish("customer.created", "e1", "{}"))
                .isInstanceOf(EventPublishException.class)
                .hasMessageContaining("No confirmation");
    }

    private void brokerResponds(Consumer<CorrelationData> behavior) {
        doAnswer(invocation -> {
            behavior.accept(invocation.getArgument(3));
            return null;
        }).when(rabbitTemplate).send(eq(EXCHANGE), any(String.class), any(Message.class), any(CorrelationData.class));
    }
}
