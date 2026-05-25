package com.dutydesk.duty.service.impl;

import com.dutydesk.duty.client.ParticipantServiceClient;
import com.dutydesk.duty.client.dto.ParticipantDTO;
import com.dutydesk.duty.dto.GetExecutionFactDTO;
import com.dutydesk.duty.dto.GetTestimonyDTO;
import com.dutydesk.duty.dto.RecordExecutionFactDTO;
import com.dutydesk.duty.entity.ExecutionFact;
import com.dutydesk.duty.entity.Template;
import com.dutydesk.duty.exception.ServiceException;
import com.dutydesk.duty.repository.ExecutionFactRepository;
import com.dutydesk.duty.repository.TemplateRepository;
import com.dutydesk.duty.service.ExecutionFactService;
import com.dutydesk.duty.service.TimeService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.datetime.standard.DateTimeContext;
import org.springframework.format.datetime.standard.DateTimeContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@Transactional
@RequiredArgsConstructor
public class ExecutionFactServiceImpl implements ExecutionFactService {

    private static final int MAX_PAGE_SIZE = 200;

    private final ExecutionFactRepository executionFactRepository;
    private final TemplateRepository templateRepository;
    private final ParticipantServiceClient participantServiceClient;
    private final TimeService timeService;

    @Override
    public UUID recordExecutionFact(RecordExecutionFactDTO dto) {
        // Validate executor exists in participant-service
        participantServiceClient.getParticipant(dto.getExecutorId());

        Template template = null;
        if (dto.getTemplateId() != null) {
            template = templateRepository.getReferenceById(dto.getTemplateId());
        }

        String description = dto.getDescription();
        if ((description == null || description.isBlank()) && template != null) {
            description = template.getDescription();
        }

        ExecutionFact fact = ExecutionFact.builder()
                .withExecutorId(dto.getExecutorId())
                .withTemplate(template)
                .withDescription(description)
                .withStartTime(timeService.utcNow())
                .build();

        return executionFactRepository.save(fact).getId();
    }

    @Override
    public GetExecutionFactDTO getById(UUID id) {
        return mapEntityToGetDTO(getRawExecutionFact(id));
    }

    @Override
    public List<GetExecutionFactDTO> getFinishedForDateRange(LocalDateTime from, LocalDateTime to, Integer pageSize) {
        return getExecutionFactDTOs(from, to, pageSize, executionFactRepository::getAllFinishedInRange);
    }

    @Override
    public List<GetExecutionFactDTO> getFinishedForDateRangeForParticipant(LocalDateTime from, LocalDateTime to,
                                                                            UUID executorId, Integer pageSize) {
        return getExecutionFactDTOs(from, to, pageSize,
                (f, t, p) -> executionFactRepository.getAllFinishedInRangeForParticipant(f, t, executorId, p));
    }

    @Override
    public List<GetExecutionFactDTO> getActiveForDateRange(LocalDateTime from, LocalDateTime to, Integer pageSize) {
        return getExecutionFactDTOs(from, to, pageSize, executionFactRepository::getAllActiveInRange);
    }

    @Override
    public List<GetExecutionFactDTO> getActiveForDateRangeForParticipant(LocalDateTime from, LocalDateTime to,
                                                                          UUID executorId, Integer pageSize) {
        return getExecutionFactDTOs(from, to, pageSize,
                (f, t, p) -> executionFactRepository.getAllActiveInRangeForParticipant(f, t, executorId, p));
    }

    @Override
    public List<GetExecutionFactDTO> getInRange(LocalDateTime from, LocalDateTime to, Integer pageSize) {
        return getExecutionFactDTOs(from, to, pageSize, executionFactRepository::getAllInRange);
    }

    @Override
    public List<GetExecutionFactDTO> getInRangeForParticipant(LocalDateTime from, LocalDateTime to,
                                                               UUID executorId, Integer pageSize) {
        return getExecutionFactDTOs(from, to, pageSize,
                (f, t, p) -> executionFactRepository.getAllInRangeForParticipant(f, t, executorId, p));
    }

    @Override
    public void finishExecution(UUID id, Authentication authentication) {
        ExecutionFact fact = getRawExecutionFact(id);
        boolean isAdmin = authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
        if (!isAdmin) {
            ParticipantDTO executor = participantServiceClient.getParticipant(fact.getExecutorId());
            if (!authentication.getName().equals(executor.getEmail())) {
                throw new ServiceException("You are not allowed to finish this execution fact", HttpStatus.FORBIDDEN);
            }
        }
        if (fact.getFinishTime() != null) {
            throw new ServiceException("Execution fact with id %s is already finished".formatted(id));
        }
        fact.setFinishTime(timeService.utcNow());
        executionFactRepository.flush();
    }

    @Override
    public void deleteExecutionFact(UUID id) {
        ExecutionFact fact = getRawExecutionFact(id);
        if (!fact.getTestimonies().isEmpty()) {
            throw new ServiceException("You can not delete this execution fact as it was testified.");
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
        if (!isAdmin) {
            ParticipantDTO executor = participantServiceClient.getParticipant(fact.getExecutorId());
            if (!auth.getName().equals(executor.getEmail())) {
                throw new ServiceException("You are not allowed to delete this execution fact", HttpStatus.FORBIDDEN);
            }
        }
        executionFactRepository.delete(fact);
    }

    private List<GetExecutionFactDTO> getExecutionFactDTOs(LocalDateTime from, LocalDateTime to, Integer pageSize,
                                                            TriFunction<LocalDateTime, LocalDateTime, PageRequest, List<ExecutionFact>> supplier) {
        DateTimeContext ctx = DateTimeContextHolder.getDateTimeContext();
        if (to == null) {
            to = timeService.utcNow();
        } else {
            to = toUtc(to, ctx);
        }
        from = toUtc(from, ctx);
        if (pageSize == null) {
            pageSize = MAX_PAGE_SIZE;
        }
        if (from.isAfter(to)) {
            throw new ServiceException("From date can not be after to date");
        }
        if (from.isAfter(timeService.utcNow())) {
            return new LinkedList<>();
        }
        return supplier.apply(from, to, PageRequest.ofSize(pageSize))
                .stream().map(this::mapEntityToGetDTO).toList();
    }

    private LocalDateTime toUtc(LocalDateTime dateTime, DateTimeContext ctx) {
        if (ctx == null) return dateTime;
        ZoneId zone = ctx.getTimeZone();
        if (zone == null) return dateTime;
        return dateTime.atZone(zone).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private GetExecutionFactDTO mapEntityToGetDTO(ExecutionFact fact) {
        // Cross-service call: resolve executor info from participant-service
        ParticipantDTO executor = participantServiceClient.getParticipant(fact.getExecutorId());

        List<GetTestimonyDTO> testimonyDTOs = fact.getTestimonies() == null ? List.of() :
                fact.getTestimonies().stream().map(t -> {
                    ParticipantDTO witness = participantServiceClient.getParticipant(t.getWitnessId());
                    return GetTestimonyDTO.builder()
                            .withId(t.getId())
                            .withWitnessId(t.getWitnessId())
                            .withWitnessEmail(witness.getEmail())
                            .withWitnessFullName(witness.getFullName())
                            .withExecutionFactId(fact.getId())
                            .withTemplateName(fact.getTemplate() != null ? fact.getTemplate().getName() : null)
                            .withTimestamp(t.getTestifiedAt().atZone(ZoneOffset.UTC))
                            .build();
                }).toList();

        return GetExecutionFactDTO.builder()
                .withId(fact.getId())
                .withStartTime(fact.getStartTime().atZone(ZoneOffset.UTC))
                .withFinishTime(fact.getFinishTime() != null ? fact.getFinishTime().atZone(ZoneOffset.UTC) : null)
                .withExecutorId(fact.getExecutorId())
                .withExecutorEmail(executor.getEmail())
                .withExecutorFullName(executor.getFullName())
                .withTemplateId(fact.getTemplate() != null ? fact.getTemplate().getId() : null)
                .withTemplateName(fact.getTemplate() != null ? fact.getTemplate().getName() : null)
                .withDescription(fact.getDescription())
                .withTestimonies(testimonyDTOs)
                .build();
    }

    private ExecutionFact getRawExecutionFact(UUID id) {
        return executionFactRepository.findById(id).orElseThrow(notFound(id));
    }

    private Supplier<ServiceException> notFound(UUID id) {
        return () -> new ServiceException("Execution fact with id %s not found".formatted(id), HttpStatus.NOT_FOUND);
    }

    @FunctionalInterface
    private interface TriFunction<A, B, C, R> {
        R apply(A a, B b, C c);
    }
}
