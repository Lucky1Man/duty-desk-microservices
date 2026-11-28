package com.dutydesk.execution.replica;

import java.time.Instant;
import java.util.UUID;

/**
 * The events this context consumes, as this context reads them. They are separate copies of the publishers'
 * JSON contracts on purpose: no shared library couples the services.
 */
public final class ReplicatedEvents {

    private ReplicatedEvents() {
    }

    /** From identity-service: ParticipantRegistered (and any later profile event with the same shape). */
    public record ParticipantEvent(UUID eventId, String type, Instant occurredAt, UUID participantId, long version,
                                   String email, String fullName, String role) {
    }

    /** From catalog-service: TemplateCreated, TemplateChanged or TemplateDeleted. */
    public record TemplateEvent(UUID eventId, String type, Instant occurredAt, UUID templateId, long version,
                                String name, String description) {

        public boolean isDeletion() {
            return "TemplateDeleted".equals(type);
        }
    }
}
