package com.dutydesk.identity.account;

import com.dutydesk.identity.outbox.Outbox;
import com.dutydesk.identity.web.ApiException;
import com.dutydesk.identity.web.Caller;
import com.dutydesk.identity.web.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Registration, lookup and password changes. Every command is one local transaction. */
@Service
@Transactional
public class AccountService {

    private static final Sort ORDER = Sort.by("fullName", "id");

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final Outbox outbox;

    public AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder, Outbox outbox) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.outbox = outbox;
    }

    /** Creates the account and stores ParticipantRegistered in the outbox, in the same transaction. */
    public UUID register(String fullName, String email, String password, Role role) {
        if (accounts.existsByEmail(email)) {
            throw ApiException.conflict("Email is already taken");
        }
        Account account = accounts.saveAndFlush(
                new Account(email, passwordEncoder.encode(password), fullName, role));
        ParticipantRegistered event = ParticipantRegistered.of(account, Instant.now());
        outbox.store(event.eventId(), ParticipantRegistered.TYPE, ParticipantRegistered.ROUTING_KEY,
                event.occurredAt(), event);
        return account.getId();
    }

    @Transactional(readOnly = true)
    public ParticipantResponse get(UUID id, Caller caller) {
        return ParticipantResponse.of(find(id), caller.isGuest());
    }

    @Transactional(readOnly = true)
    public ParticipantResponse getByEmail(String email, Caller caller) {
        Account account = accounts.findByEmail(email)
                .orElseThrow(() -> ApiException.notFound("Participant %s not found".formatted(email)));
        return ParticipantResponse.of(account, caller.isGuest());
    }

    @Transactional(readOnly = true)
    public PageResponse<ParticipantResponse> list(int page, int pageSize, Caller caller) {
        PageResponse.validate(page, pageSize);
        return PageResponse.of(accounts.findAll(PageRequest.of(page, pageSize, ORDER)),
                account -> ParticipantResponse.of(account, caller.isGuest()));
    }

    /** Only the participant themselves or an admin, and the old password must match. */
    public void changePassword(UUID id, String oldPassword, String newPassword, Caller caller) {
        Account account = find(id);
        if (!account.getId().equals(caller.id()) && !caller.isAdmin()) {
            throw ApiException.forbidden("You may change only your own password");
        }
        if (!passwordEncoder.matches(oldPassword, account.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Old password is incorrect");
        }
        account.changePasswordHash(passwordEncoder.encode(newPassword));
    }

    /** The account for a login, when the email exists and the password matches. */
    @Transactional(readOnly = true)
    public Optional<Account> authenticate(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        return accounts.findByEmail(email)
                .filter(account -> passwordEncoder.matches(password, account.getPasswordHash()));
    }

    private Account find(UUID id) {
        return accounts.findById(id)
                .orElseThrow(() -> ApiException.notFound("Participant %s not found".formatted(id)));
    }
}
