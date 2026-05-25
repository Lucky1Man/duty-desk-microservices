package com.dutydesk.participant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateCredentialDTO {
    private String email;
    private String password;
    private String role;
}
