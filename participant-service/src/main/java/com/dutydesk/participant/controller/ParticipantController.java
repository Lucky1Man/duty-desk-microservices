package com.dutydesk.participant.controller;

import com.dutydesk.participant.dto.ChangePasswordDTO;
import com.dutydesk.participant.dto.GetParticipantDTO;
import com.dutydesk.participant.dto.RegisterParticipantDTO;
import com.dutydesk.participant.service.ParticipantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/participants")
public class ParticipantController {

    private final ParticipantService participantService;

    @PostMapping
    public ResponseEntity<UUID> register(@RequestBody RegisterParticipantDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(participantService.registerParticipant(dto));
    }

    @GetMapping("/{identifier}")
    public GetParticipantDTO getParticipant(@PathVariable String identifier) {
        return participantService.getParticipant(identifier);
    }

    @GetMapping
    public List<GetParticipantDTO> getParticipants(
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "200") Integer pageSize) {
        return participantService.getParticipants(page, pageSize);
    }

    @PostMapping("/{identifier}/password")
    public void changePassword(@PathVariable String identifier, @RequestBody ChangePasswordDTO dto) {
        participantService.changePassword(identifier, dto);
    }
}
