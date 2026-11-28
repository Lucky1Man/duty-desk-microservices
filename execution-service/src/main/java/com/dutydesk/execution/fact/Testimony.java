package com.dutydesk.execution.fact;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** A participant confirms that someone else's execution fact happened. */
@Entity
@Table(name = "testimonies")
public class Testimony {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "execution_fact_id", nullable = false)
    private UUID factId;

    @Column(nullable = false)
    private UUID witnessId;

    @Column(nullable = false)
    private Instant timestamp;

    protected Testimony() {
    }

    public Testimony(UUID factId, UUID witnessId, Instant timestamp) {
        this.factId = factId;
        this.witnessId = witnessId;
        this.timestamp = timestamp;
    }

    public UUID getId() {
        return id;
    }
}
