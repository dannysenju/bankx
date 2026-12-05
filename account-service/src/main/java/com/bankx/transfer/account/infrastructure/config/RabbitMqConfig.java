package com.bankx.transfer.account.infrastructure.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    @Bean
    public TopicExchange customerExchange(MessagingProperties properties) {
        return new TopicExchange(properties.customerExchange(), true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange(MessagingProperties properties) {
        return new DirectExchange(properties.deadLetterExchange(), true, false);
    }

    @Bean
    public Queue customerEventsQueue(MessagingProperties properties) {
        return QueueBuilder.durable(properties.customerEventsQueue())
                .deadLetterExchange(properties.deadLetterExchange())
                .deadLetterRoutingKey(properties.customerEventsDeadLetterQueue())
                .build();
    }

    @Bean
    public Queue customerEventsDeadLetterQueue(MessagingProperties properties) {
        return QueueBuilder.durable(properties.customerEventsDeadLetterQueue()).build();
    }

    @Bean
    public Binding customerEventsBinding(Queue customerEventsQueue, TopicExchange customerExchange,
                                         MessagingProperties properties) {
        return BindingBuilder.bind(customerEventsQueue)
                .to(customerExchange)
                .with(properties.customerEventsRoutingKey());
    }

    @Bean
    public Binding customerEventsDeadLetterBinding(Queue customerEventsDeadLetterQueue,
                                                   DirectExchange deadLetterExchange,
                                                   MessagingProperties properties) {
        return BindingBuilder.bind(customerEventsDeadLetterQueue)
                .to(deadLetterExchange)
                .with(properties.customerEventsDeadLetterQueue());
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
