package com.dutydesk.identity.account;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration event: a new account exists. It carries the full public profile and the aggregate version
 * (event-carried state transfer), so a consumer never has to call back. The password hash never leaves Identity.
 */
public record ParticipantRegistered(UUID eventId, String type, Instant occurredAt, UUID participantId,
                                    long version, String email, String fullName, String role) {

    public static final String TYPE = "ParticipantRegistered";
    public static final String ROUTING_KEY = "participant.registered";

    public static ParticipantRegistered of(Account account, Instant occurredAt) {
        return new ParticipantRegistered(UUID.randomUUID(), TYPE, occurredAt, account.getId(), account.getVersion(),
                account.getEmail(), account.getFullName(), account.getRole().name());
    }
}
