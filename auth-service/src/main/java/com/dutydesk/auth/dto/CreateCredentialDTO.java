package com.dutydesk.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateCredentialDTO {

    @NotNull
    @Email
    @Length(min = 3, max = 320)
    private String email;

    @NotNull
    @Length(min = 8, max = 72)
    private String password;

    private String role;
}
