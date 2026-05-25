package com.dutydesk.participant.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder(setterPrefix = "with")
@NoArgsConstructor
@AllArgsConstructor
public class GetParticipantDTO {
    private UUID id;
    private String fullName;
    private String email;
    private String role;
    private String jwt;
}
