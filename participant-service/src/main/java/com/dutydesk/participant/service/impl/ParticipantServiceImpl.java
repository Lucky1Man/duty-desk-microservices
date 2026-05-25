package com.dutydesk.participant.service.impl;

import com.dutydesk.participant.client.AuthServiceClient;
import com.dutydesk.participant.dto.ChangePasswordDTO;
import com.dutydesk.participant.dto.CreateCredentialDTO;
import com.dutydesk.participant.dto.GetParticipantDTO;
import com.dutydesk.participant.dto.RegisterParticipantDTO;
import com.dutydesk.participant.entity.Participant;
import com.dutydesk.participant.exception.ServiceException;
import com.dutydesk.participant.repository.ParticipantRepository;
import com.dutydesk.participant.service.ParticipantService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@Transactional
@RequiredArgsConstructor
public class ParticipantServiceImpl implements ParticipantService {

    private final ParticipantRepository participantRepository;
    private final AuthServiceClient authServiceClient;

    @Override
    public UUID registerParticipant(RegisterParticipantDTO dto) {
        if (participantRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new ServiceException("Email is already taken");
        }
        Participant participant = Participant.builder()
                .withFullName(dto.getFullName())
                .withEmail(dto.getEmail())
                .withRole("PARTICIPANT")
                .build();
        UUID id = participantRepository.saveAndFlush(participant).getId();
        // Credential creation delegated to auth-service — cross-service call
        authServiceClient.createCredential(
                new CreateCredentialDTO(dto.getEmail(), dto.getPassword(), "PARTICIPANT")
        );
        return id;
    }

    @Override
    public GetParticipantDTO getParticipant(String identifier) {
        return mapToDTO(getRawParticipant(identifier));
    }

    @Override
    public List<GetParticipantDTO> getParticipants(int page, int pageSize) {
        return participantRepository.findAll(PageRequest.of(page, pageSize))
                .stream().map(this::mapToDTO).toList();
    }

    @Override
    public void changePassword(String identifier, ChangePasswordDTO dto) {
        Participant participant = getRawParticipant(identifier);
        // Password change delegated to auth-service — cross-service call
        authServiceClient.changePassword(participant.getEmail(), dto);
    }

    private Participant getRawParticipant(String identifier) {
        try {
            UUID id = UUID.fromString(identifier);
            return participantRepository.findById(id).orElseThrow(notFound(identifier));
        } catch (IllegalArgumentException e) {
            return participantRepository.findByEmail(identifier).orElseThrow(notFound(identifier));
        }
    }

    private GetParticipantDTO mapToDTO(Participant p) {
        return GetParticipantDTO.builder()
                .withId(p.getId())
                .withFullName(p.getFullName())
                .withEmail(p.getEmail())
                .withRole(p.getRole())
                .build();
    }

    private Supplier<ServiceException> notFound(String identifier) {
        return () -> new ServiceException(
                "Participant with identifier %s not found".formatted(identifier), HttpStatus.NOT_FOUND);
    }
}
