package com.dutydesk.auth.dto;

import com.dutydesk.auth.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder(setterPrefix = "with")
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponseDTO {
    private UUID id;
    private String fullName;
    private String email;
    private Role role;
    private String jwt;
}
