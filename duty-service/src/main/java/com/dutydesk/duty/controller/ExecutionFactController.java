package com.dutydesk.duty.controller;

import com.dutydesk.duty.dto.GetExecutionFactDTO;
import com.dutydesk.duty.dto.GetTestimonyDTO;
import com.dutydesk.duty.dto.RecordExecutionFactDTO;
import com.dutydesk.duty.service.ExecutionFactService;
import com.dutydesk.duty.service.TestimonyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/execution-facts")
public class ExecutionFactController {

    private final ExecutionFactService executionFactService;
    private final TestimonyService testimonyService;

    @PostMapping
    public ResponseEntity<UUID> recordExecutionFact(@RequestBody RecordExecutionFactDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(executionFactService.recordExecutionFact(dto));
    }

    @GetMapping("/{id}")
    public GetExecutionFactDTO getById(@PathVariable UUID id) {
        return executionFactService.getById(id);
    }

    @GetMapping(path = "/finished", params = {"from"})
    public List<GetExecutionFactDTO> getFinishedForDateRange(
            @RequestParam LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam(required = false) Integer pageSize) {
        return executionFactService.getFinishedForDateRange(from, to, pageSize);
    }

    @GetMapping(path = "/finished", params = {"from", "executorId"})
    public List<GetExecutionFactDTO> getFinishedForDateRangeForExecutor(
            @RequestParam LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam UUID executorId,
            @RequestParam(required = false) Integer pageSize) {
        return executionFactService.getFinishedForDateRangeForParticipant(from, to, executorId, pageSize);
    }

    @GetMapping(path = "/active", params = {"from"})
    public List<GetExecutionFactDTO> getActiveForDateRange(
            @RequestParam LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam(required = false) Integer pageSize) {
        return executionFactService.getActiveForDateRange(from, to, pageSize);
    }

    @GetMapping(path = "/active", params = {"from", "executorId"})
    public List<GetExecutionFactDTO> getActiveForDateRangeForExecutor(
            @RequestParam LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam UUID executorId,
            @RequestParam(required = false) Integer pageSize) {
        return executionFactService.getActiveForDateRangeForParticipant(from, to, executorId, pageSize);
    }

    @GetMapping(params = {"from"})
    public List<GetExecutionFactDTO> getForDateRange(
            @RequestParam LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam(required = false) Integer pageSize) {
        return executionFactService.getInRange(from, to, pageSize);
    }

    @GetMapping(params = {"from", "executorId"})
    public List<GetExecutionFactDTO> getForDateRangeForExecutor(
            @RequestParam LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam UUID executorId,
            @RequestParam(required = false) Integer pageSize) {
        return executionFactService.getInRangeForParticipant(from, to, executorId, pageSize);
    }

    @PostMapping("/finished")
    public void finishExecution(@RequestBody UUID executionFactId, Authentication authentication) {
        executionFactService.finishExecution(executionFactId, authentication);
    }

    @DeleteMapping("/{id}")
    public void deleteExecutionFact(@PathVariable UUID id) {
        executionFactService.deleteExecutionFact(id);
    }

    @PostMapping("/{executionFactId}/testimonies")
    public ResponseEntity<UUID> testifyExecutionFact(@PathVariable UUID executionFactId,
                                                      Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(testimonyService.testifyExecutionFact(executionFactId, authentication));
    }

    @GetMapping("/{executionFactId}/testimonies")
    public List<GetTestimonyDTO> getTestimoniesForExecutionFact(
            @PathVariable UUID executionFactId,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "200") Integer pageSize) {
        return testimonyService.getTestimoniesForExecutionFact(executionFactId, page, pageSize);
    }
}
