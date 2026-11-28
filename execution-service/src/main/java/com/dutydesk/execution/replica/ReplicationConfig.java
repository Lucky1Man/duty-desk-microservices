package com.dutydesk.execution.replica;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares this context's queues and binds them to the publishers' exchanges. Exchanges are declared here too
 * (declaring is idempotent), so the services can start in any order. Messages that keep failing go to a
 * dead-letter queue instead of being lost or retried forever.
 */
@Configuration
public class ReplicationConfig {

    @Value("${replication.dead-letter-exchange}")
    private String deadLetterExchange;

    @Bean
    public TopicExchange identityEvents(@Value("${replication.identity-exchange}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    public TopicExchange catalogEvents(@Value("${replication.catalog-exchange}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    public Queue participantEventsQueue(@Value("${replication.participant-queue}") String name) {
        return QueueBuilder.durable(name).deadLetterExchange(deadLetterExchange).build();
    }

    @Bean
    public Queue templateEventsQueue(@Value("${replication.template-queue}") String name) {
        return QueueBuilder.durable(name).deadLetterExchange(deadLetterExchange).build();
    }

    @Bean
    public Binding participantEventsBinding(Queue participantEventsQueue, TopicExchange identityEvents) {
        return BindingBuilder.bind(participantEventsQueue).to(identityEvents).with("participant.#");
    }

    @Bean
    public Binding templateEventsBinding(Queue templateEventsQueue, TopicExchange catalogEvents) {
        return BindingBuilder.bind(templateEventsQueue).to(catalogEvents).with("template.#");
    }

    @Bean
    public FanoutExchange deadLetters() {
        return new FanoutExchange(deadLetterExchange, true, false);
    }

    @Bean
    public Queue deadLetterQueue(@Value("${replication.dead-letter-queue}") String name) {
        return QueueBuilder.durable(name).build();
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, FanoutExchange deadLetters) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetters);
    }

    /** JSON bodies are read into the listener's parameter type; publisher class names are never needed. */
    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
