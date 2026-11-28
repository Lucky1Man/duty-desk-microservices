package com.dutydesk.execution.fact;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ExecutionFactRepository extends JpaRepository<ExecutionFact, UUID> {
}
