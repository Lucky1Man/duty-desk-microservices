package com.dutydesk.execution.replica;

import com.dutydesk.execution.replica.ReplicatedEvents.ParticipantEvent;
import com.dutydesk.execution.replica.ReplicatedEvents.TemplateEvent;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Keeps the replicas up to date from the other contexts' events. Applying an event is idempotent: an event
 * whose version is not newer than the stored row changes nothing, so redeliveries and reordering are harmless.
 * The time from the event's occurredAt to its application is recorded as event_replication_lag_seconds.
 */
@Component
public class ReplicationListener {

    private static final Logger log = LoggerFactory.getLogger(ReplicationListener.class);

    private final ParticipantViewRepository participants;
    private final TemplateViewRepository templates;
    private final NamedParameterJdbcTemplate jdbc;
    private final MeterRegistry meters;

    public ReplicationListener(ParticipantViewRepository participants, TemplateViewRepository templates,
                               NamedParameterJdbcTemplate jdbc, MeterRegistry meters) {
        this.participants = participants;
        this.templates = templates;
        this.jdbc = jdbc;
        this.meters = meters;
    }

    @RabbitListener(queues = "${replication.participant-queue}")
    @Transactional
    public void onParticipantEvent(ParticipantEvent event) {
        boolean applied = participants.apply(event.participantId(), event.fullName(), event.email(),
                event.version());
        recordLag(event.type(), event.occurredAt(), applied);
    }

    @RabbitListener(queues = "${replication.template-queue}")
    @Transactional
    public void onTemplateEvent(TemplateEvent event) {
        boolean applied;
        if (event.isDeletion()) {
            applied = templates.applyDeleted(event.templateId(), event.version());
            // Facts keep their description snapshot but lose the link to the deleted template.
            jdbc.update("UPDATE execution_facts SET template_id = NULL WHERE template_id = :id",
                    new MapSqlParameterSource("id", event.templateId()));
        } else {
            applied = templates.apply(event.templateId(), event.name(), event.description(), event.version());
        }
        recordLag(event.type(), event.occurredAt(), applied);
    }

    private void recordLag(String eventType, Instant occurredAt, boolean applied) {
        if (!applied) {
            log.debug("Ignored {}: not newer than the replica", eventType);
        }
        Timer.builder("event.replication.lag")
                .description("Time from an event's occurredAt in the publisher to its application here")
                .tag("event", eventType)
                .register(meters)
                .record(Duration.between(occurredAt, Instant.now()));
    }
}
