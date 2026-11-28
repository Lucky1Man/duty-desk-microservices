package com.dutydesk.identity.outbox;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** The topic exchange this context publishes to. Consumers bind their own queues to it. */
@Configuration
@EnableScheduling
public class OutboxConfig {

    @Bean
    public TopicExchange eventsExchange(@Value("${outbox.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }
}
