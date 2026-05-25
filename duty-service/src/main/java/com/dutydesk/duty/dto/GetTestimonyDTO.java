package com.dutydesk.duty.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder(setterPrefix = "with")
@NoArgsConstructor
@AllArgsConstructor
public class GetTestimonyDTO {
    private UUID id;
    private UUID witnessId;
    private String witnessEmail;
    private String witnessFullName;
    private UUID executionFactId;
    private String templateName;
    private LocalDateTime testifiedAt;
}
