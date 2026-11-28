package com.dutydesk.identity.account;

import com.dutydesk.identity.token.TokenService;
import com.dutydesk.identity.token.TokenService.IssuedToken;
import com.dutydesk.identity.web.ApiException;
import com.dutydesk.identity.web.TimeZoneFilter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    /** Response of a login. The expiry is shown in the request time zone. */
    public record LoginResponse(String token, OffsetDateTime expiresAt, ParticipantResponse participant) {
    }

    private final AccountService accounts;
    private final TokenService tokens;

    public AuthController(AccountService accounts, TokenService tokens) {
        this.accounts = accounts;
        this.tokens = tokens;
    }

    /** Logs in. 401 for an unknown email or a wrong password, without telling which. */
    @PostMapping("/jwt")
    public LoginResponse login(@RequestBody AccountRequests.Login request,
                               @RequestAttribute(TimeZoneFilter.ATTRIBUTE) ZoneId zone) {
        Account account = accounts.authenticate(request.email(), request.password())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        IssuedToken token = tokens.issue(account);
        return new LoginResponse(token.value(), token.expiresAt().atZone(zone).toOffsetDateTime(),
                ParticipantResponse.of(account, false));
    }
}
