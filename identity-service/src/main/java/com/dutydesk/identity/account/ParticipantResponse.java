package com.dutydesk.identity.account;

import java.util.UUID;

import static com.dutydesk.identity.web.Masking.maskIf;

/** A participant as the API shows it. Guests get the name and email masked. */
public record ParticipantResponse(UUID id, String fullName, String email, String role) {

    public static ParticipantResponse of(Account account, boolean masked) {
        return new ParticipantResponse(account.getId(), maskIf(masked, account.getFullName()),
                maskIf(masked, account.getEmail()), account.getRole().name());
    }
}
