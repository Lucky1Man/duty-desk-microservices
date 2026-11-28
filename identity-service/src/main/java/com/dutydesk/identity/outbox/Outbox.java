package com.dutydesk.identity.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Writes integration events into the outbox table. It must run inside the transaction that changes the data, so
 * the data and its event are committed together or not at all.
 */
@Component
public class Outbox {

    /** Published inside the transaction; the relay reacts to it after the commit. */
    public record EventStored() {
    }

    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher publisher;

    public Outbox(OutboxRepository repository, ObjectMapper objectMapper, ApplicationEventPublisher publisher) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.publisher = publisher;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void store(UUID eventId, String eventType, String routingKey, Instant occurredAt, Object payload) {
        repository.save(new OutboxEvent(eventId, eventType, routingKey, toJson(payload), occurredAt));
        publisher.publishEvent(new EventStored());
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize event " + payload.getClass().getSimpleName(), e);
        }
    }
}
