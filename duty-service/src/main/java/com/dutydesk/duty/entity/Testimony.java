package com.dutydesk.duty.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "testimonies")
@Getter
@Setter
@Builder(setterPrefix = "with")
@NoArgsConstructor
@AllArgsConstructor
public class Testimony {

    @Id
    @GeneratedValue
    @Column(name = "id", nullable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "witness_id", nullable = false, columnDefinition = "uuid")
    private UUID witnessId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "execution_fact_id", referencedColumnName = "id", nullable = false)
    private ExecutionFact executionFact;

    @Column(name = "testified_at", nullable = false)
    private LocalDateTime testifiedAt;
}
