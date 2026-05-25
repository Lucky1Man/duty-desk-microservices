package com.dutydesk.duty.service.impl;

import com.dutydesk.duty.client.ParticipantServiceClient;
import com.dutydesk.duty.client.dto.ParticipantDTO;
import com.dutydesk.duty.dto.GetTestimonyDTO;
import com.dutydesk.duty.entity.Testimony;
import com.dutydesk.duty.exception.ServiceException;
import com.dutydesk.duty.repository.ExecutionFactRepository;
import com.dutydesk.duty.repository.TestimonyRepository;
import com.dutydesk.duty.service.TestimonyService;
import com.dutydesk.duty.service.TimeService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class TestimonyServiceImpl implements TestimonyService {

    private final TestimonyRepository testimonyRepository;
    private final ExecutionFactRepository executionFactRepository;
    private final ParticipantServiceClient participantServiceClient;
    private final TimeService timeService;

    @Override
    public UUID testifyExecutionFact(UUID executionFactId, Authentication authentication) {
        // Resolve witness UUID from their email (JWT subject)
        ParticipantDTO witness = participantServiceClient.getParticipantByEmail(authentication.getName());
        UUID witnessId = witness.getId();

        // Verify the execution fact exists
        executionFactRepository.findById(executionFactId)
                .orElseThrow(() -> new ServiceException(
                        "Execution fact with id %s not found".formatted(executionFactId), HttpStatus.NOT_FOUND));

        // Guard against duplicate testimony
        testimonyRepository.findByExecutionFactIdAndWitnessId(executionFactId, witnessId)
                .ifPresent(t -> {
                    throw new ServiceException(
                            "Execution fact with id %s was already testified by %s"
                                    .formatted(executionFactId, witnessId));
                });

        return testimonyRepository.save(
                Testimony.builder()
                        .withExecutionFact(executionFactRepository.getReferenceById(executionFactId))
                        .withWitnessId(witnessId)
                        .withTestifiedAt(timeService.utcNow())
                        .build()
        ).getId();
    }

    @Override
    public List<GetTestimonyDTO> getTestimoniesForExecutionFact(UUID executionFactId, int page, int pageSize) {
        return testimonyRepository.findAllByExecutionFactId(executionFactId, PageRequest.of(page, pageSize))
                .stream().map(t -> {
                    ParticipantDTO witness = participantServiceClient.getParticipant(t.getWitnessId());
                    String templateName = t.getExecutionFact().getTemplate() != null
                            ? t.getExecutionFact().getTemplate().getName()
                            : null;
                    return GetTestimonyDTO.builder()
                            .withId(t.getId())
                            .withWitnessId(t.getWitnessId())
                            .withWitnessEmail(witness.getEmail())
                            .withWitnessFullName(witness.getFullName())
                            .withExecutionFactId(executionFactId)
                            .withTemplateName(templateName)
                            .withTimestamp(t.getTestifiedAt().atZone(ZoneOffset.UTC))
                            .build();
                }).toList();
    }
}
