package com.dutydesk.execution.fact;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TestimonyRepository extends JpaRepository<Testimony, UUID> {

    boolean existsByFactId(UUID factId);

    boolean existsByFactIdAndWitnessId(UUID factId, UUID witnessId);
}
