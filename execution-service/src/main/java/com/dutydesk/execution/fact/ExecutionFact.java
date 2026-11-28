package com.dutydesk.execution.fact;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * The core aggregate: somebody did a duty. Executor and template are plain ids that point into other contexts;
 * their names are read from the local replicas. The description is a snapshot taken at record time.
 */
@Entity
@Table(name = "execution_facts")
public class ExecutionFact {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID executorId;

    private UUID templateId;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private Instant startTime;

    private Instant finishTime;

    @Version
    private Long version;

    protected ExecutionFact() {
    }

    public ExecutionFact(UUID executorId, UUID templateId, String description, Instant startTime) {
        this.executorId = executorId;
        this.templateId = templateId;
        this.description = description;
        this.startTime = startTime;
    }

    public boolean isExecutedBy(UUID participantId) {
        return executorId.equals(participantId);
    }

    public boolean isFinished() {
        return finishTime != null;
    }

    public void finish(Instant now) {
        if (isFinished()) {
            throw new IllegalStateException("Execution fact " + id + " is already finished");
        }
        this.finishTime = now;
    }

    public UUID getId() {
        return id;
    }
}
