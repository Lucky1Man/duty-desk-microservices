package com.dutydesk.duty.service;

import com.dutydesk.duty.dto.GetExecutionFactDTO;
import com.dutydesk.duty.dto.RecordExecutionFactDTO;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ExecutionFactService {

    UUID recordExecutionFact(RecordExecutionFactDTO dto);

    GetExecutionFactDTO getById(UUID id);

    List<GetExecutionFactDTO> getFinishedForDateRange(LocalDateTime from, LocalDateTime to, Integer pageSize);

    List<GetExecutionFactDTO> getFinishedForDateRangeForParticipant(LocalDateTime from, LocalDateTime to,
                                                                     UUID executorId, Integer pageSize);

    List<GetExecutionFactDTO> getActiveForDateRange(LocalDateTime from, LocalDateTime to, Integer pageSize);

    List<GetExecutionFactDTO> getActiveForDateRangeForParticipant(LocalDateTime from, LocalDateTime to,
                                                                   UUID executorId, Integer pageSize);

    List<GetExecutionFactDTO> getInRange(LocalDateTime from, LocalDateTime to, Integer pageSize);

    List<GetExecutionFactDTO> getInRangeForParticipant(LocalDateTime from, LocalDateTime to,
                                                        UUID executorId, Integer pageSize);

    void finishExecution(UUID id, Authentication authentication);

    void deleteExecutionFact(UUID id);
}
