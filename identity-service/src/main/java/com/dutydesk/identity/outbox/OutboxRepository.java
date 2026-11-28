package com.dutydesk.identity.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    /**
     * The oldest waiting events, locked for this transaction. SKIP LOCKED lets several relays (threads or service
     * replicas) work at the same time without taking the same event twice.
     */
    @Query(nativeQuery = true, value = """
            SELECT * FROM outbox_events
            ORDER BY id
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """)
    List<OutboxEvent> lockOldest(@Param("limit") int limit);
}
