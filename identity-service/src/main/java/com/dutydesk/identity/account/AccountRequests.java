package com.dutydesk.identity.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request bodies of the Identity API. */
public final class AccountRequests {

    static final String PASSWORD_CHARACTERS = "^[\\p{IsLatin}\\p{Nd}_&-]*$";
    static final String PASSWORD_MESSAGE =
            "The only allowed characters for password are english letters, number, _, & and -";

    private AccountRequests() {
    }

    public record Login(String email, String password) {
    }

    public record Register(
            @NotNull(message = "Participant must have full name")
            @Size(min = 1, max = 100)
            String fullName,

            @NotNull(message = "Participant must have email")
            @Size(min = 3, max = 320)
            @Email
            String email,

            @NotNull(message = "Participant must have password")
            @Size(min = 8, max = 72)
            @Pattern(regexp = PASSWORD_CHARACTERS, message = PASSWORD_MESSAGE)
            String password) {
    }

    public record ChangePassword(
            @NotNull(message = "You must provide old password")
            String oldPassword,

            @NotNull(message = "You must provide new password")
            @Size(min = 8, max = 72)
            @Pattern(regexp = PASSWORD_CHARACTERS, message = PASSWORD_MESSAGE)
            String newPassword) {
    }
}
