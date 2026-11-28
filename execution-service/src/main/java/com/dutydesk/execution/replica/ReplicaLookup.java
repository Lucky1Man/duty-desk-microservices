package com.dutydesk.execution.replica;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Finds replicated participants and templates referenced by id in a request body.
 *
 * <p>Deliberate trade-off: a client may create a template or participant and use its id in the very next
 * request, before its event has reached this service. Answering 422 "unknown" would be wrong, and calling the
 * owning service would bring back synchronous coupling. So on a miss the lookup polls the local replica for a
 * short, bounded time (default every 20 ms for up to 2 s) before giving up. Misses are rare in real use, so the
 * normal path costs nothing extra. Each wait is recorded as replica_wait_seconds{outcome=found|missing}.
 */
@Component
public class ReplicaLookup {

    private final ParticipantViewRepository participants;
    private final TemplateViewRepository templates;
    private final MeterRegistry meters;
    private final Duration timeout;
    private final Duration pollInterval;

    public ReplicaLookup(ParticipantViewRepository participants, TemplateViewRepository templates,
                         MeterRegistry meters,
                         @Value("${replication.wait-timeout-ms}") long timeoutMs,
                         @Value("${replication.wait-poll-interval-ms}") long pollIntervalMs) {
        this.participants = participants;
        this.templates = templates;
        this.meters = meters;
        this.timeout = Duration.ofMillis(timeoutMs);
        this.pollInterval = Duration.ofMillis(pollIntervalMs);
    }

    /** True when the participant is known here, waiting boundedly for its event on a miss. */
    public boolean participantExists(UUID id) {
        return awaitReplica("participant", () -> participants.exists(id) ? Optional.of(true) : Optional.empty())
                .isPresent();
    }

    /** True when the template is known and not deleted, waiting boundedly for its event on a miss. */
    public boolean templateExists(UUID id) {
        return awaitReplica("template", () -> templates.find(id).map(view -> !view.deleted()))
                .orElse(false);
    }

    /** Runs the lookup until it finds a row or the timeout passes. Must not run inside a transaction. */
    private <T> Optional<T> awaitReplica(String replica, Supplier<Optional<T>> lookup) {
        Optional<T> found = lookup.get();
        if (found.isPresent()) {
            return found;
        }
        long started = System.nanoTime();
        long deadline = started + timeout.toNanos();
        while (found.isEmpty() && System.nanoTime() < deadline) {
            sleep();
            found = lookup.get();
        }
        Timer.builder("replica.wait")
                .description("Requests that waited for a replica row that was not there yet")
                .tag("replica", replica)
                .tag("outcome", found.isPresent() ? "found" : "missing")
                .register(meters)
                .record(Duration.ofNanos(System.nanoTime() - started));
        return found;
    }

    private void sleep() {
        try {
            Thread.sleep(pollInterval.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a replica", e);
        }
    }
}
