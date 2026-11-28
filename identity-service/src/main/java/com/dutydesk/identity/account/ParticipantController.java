package com.dutydesk.identity.account;

import com.dutydesk.identity.web.Caller;
import com.dutydesk.identity.web.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/participants")
public class ParticipantController {

    /** Body of every 201 Created response. */
    public record Created(UUID id) {
    }

    private final AccountService accounts;

    public ParticipantController(AccountService accounts) {
        this.accounts = accounts;
    }

    /** Registers a participant (ADMIN only, see SecurityConfig). 409 if the email is taken. */
    @PostMapping
    public ResponseEntity<Created> register(@Valid @RequestBody AccountRequests.Register request) {
        UUID id = accounts.register(request.fullName(), request.email(), request.password(), Role.PARTICIPANT);
        return ResponseEntity.created(URI.create("/api/v1/participants/" + id)).body(new Created(id));
    }

    @GetMapping("/{id}")
    public ParticipantResponse get(@PathVariable UUID id, Caller caller) {
        return accounts.get(id, caller);
    }

    @GetMapping("/by-email/{email}")
    public ParticipantResponse getByEmail(@PathVariable String email, Caller caller) {
        return accounts.getByEmail(email, caller);
    }

    /** Sorted by full name. */
    @GetMapping
    public PageResponse<ParticipantResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageResponse.DEFAULT_PAGE_SIZE) int pageSize,
            Caller caller) {
        return accounts.list(page, pageSize, caller);
    }

    @PostMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@PathVariable UUID id, @Valid @RequestBody AccountRequests.ChangePassword request,
                               Caller caller) {
        accounts.changePassword(id, request.oldPassword(), request.newPassword(), caller);
    }
}
