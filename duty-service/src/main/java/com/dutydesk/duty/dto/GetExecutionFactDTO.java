package com.dutydesk.duty.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder(setterPrefix = "with")
@NoArgsConstructor
@AllArgsConstructor
public class GetExecutionFactDTO {
    private UUID id;
    private LocalDateTime startTime;
    private LocalDateTime finishTime;
    private UUID executorId;
    private String executorEmail;
    private String executorFullName;
    private UUID templateId;
    private String templateName;
    private String description;
    private List<GetTestimonyDTO> testimonies;
}
