package com.dutydesk.auth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordDTO {

    @NotNull(message = "You must provide old password.")
    private String oldPassword;

    @NotNull(message = "You must provide new password.")
    @Length(min = 8, max = 72)
    private String newPassword;
}
