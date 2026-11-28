package com.dutydesk.identity.outbox;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Moves events from the outbox table to RabbitMQ. It runs right after a transaction that stored an event commits,
 * and on a schedule to pick up leftovers (for example when the broker was down). Delivery is at least once:
 * an event is deleted only after the broker confirmed it, and consumers ignore duplicates by version.
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository repository;
    private final RabbitTemplate rabbitTemplate;
    private final TransactionTemplate transaction;
    private final String exchange;
    private final int batchSize;

    /**
     * One relay thread. While one run is waiting, further triggers are dropped: the waiting run will see their
     * events anyway. This keeps a burst of commits from queueing a burst of relay runs.
     */
    private final ThreadPoolExecutor trigger = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1), new ThreadPoolExecutor.DiscardPolicy());

    public OutboxRelay(OutboxRepository repository, RabbitTemplate rabbitTemplate, TransactionTemplate transaction,
                       @Value("${outbox.exchange}") String exchange, @Value("${outbox.batch-size}") int batchSize) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
        this.transaction = transaction;
        this.exchange = exchange;
        this.batchSize = batchSize;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(Outbox.EventStored event) {
        trigger.execute(this::relayAll);
    }

    @Scheduled(fixedDelayString = "${outbox.sweep-interval-ms}")
    public void sweep() {
        relayAll();
    }

    private void relayAll() {
        try {
            int relayed;
            do {
                relayed = transaction.execute(status -> relayBatch());
            } while (relayed == batchSize);
        } catch (RuntimeException e) {
            log.warn("Outbox relay failed, the next sweep retries: {}", e.getMessage());
        }
    }

    private int relayBatch() {
        List<OutboxEvent> events = repository.lockOldest(batchSize);
        if (events.isEmpty()) {
            return 0;
        }
        rabbitTemplate.invoke(operations -> {
            events.forEach(event -> operations.send(exchange, event.getRoutingKey(), toMessage(event)));
            operations.waitForConfirmsOrDie(5_000);
            return null;
        });
        repository.deleteAllInBatch(events);
        return events.size();
    }

    private static Message toMessage(OutboxEvent event) {
        return MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setMessageId(event.getEventId().toString())
                .setType(event.getEventType())
                .setTimestamp(Date.from(event.getOccurredAt()))
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
    }

    @PreDestroy
    void stop() {
        trigger.shutdown();
    }
}
