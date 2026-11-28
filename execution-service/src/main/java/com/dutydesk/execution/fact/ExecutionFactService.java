package com.dutydesk.execution.fact;

import com.dutydesk.execution.replica.ParticipantViewRepository;
import com.dutydesk.execution.replica.ReplicaLookup;
import com.dutydesk.execution.replica.TemplateViewRepository;
import com.dutydesk.execution.replica.TemplateViewRepository.TemplateView;
import com.dutydesk.execution.web.ApiException;
import com.dutydesk.execution.web.Caller;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Commands on execution facts and testimonies. Authorization uses the JWT claims only; data from other contexts
 * comes from the local replicas. No command calls another service.
 */
@Service
public class ExecutionFactService {

    private final ExecutionFactRepository facts;
    private final TestimonyRepository testimonies;
    private final ParticipantViewRepository participants;
    private final TemplateViewRepository templates;
    private final ReplicaLookup replicas;
    private final TransactionTemplate transaction;

    public ExecutionFactService(ExecutionFactRepository facts, TestimonyRepository testimonies,
                                ParticipantViewRepository participants, TemplateViewRepository templates,
                                ReplicaLookup replicas, TransactionTemplate transaction) {
        this.facts = facts;
        this.testimonies = testimonies;
        this.participants = participants;
        this.templates = templates;
        this.replicas = replicas;
        this.transaction = transaction;
    }

    /**
     * Participants record facts only for themselves; admins for anyone. The replica checks run before the
     * transaction because they may wait for a late event, and a waiting request must not hold a connection.
     */
    public UUID record(RecordFactRequest request, Caller caller) {
        boolean forThemselves = request.executorId().equals(caller.id());
        if (!forThemselves && !caller.isAdmin()) {
            throw ApiException.forbidden("You may record execution facts only for yourself");
        }
        if (!forThemselves && !replicas.participantExists(request.executorId())) {
            throw unknown("Executor %s does not exist".formatted(request.executorId()));
        }
        if (request.templateId() != null && !replicas.templateExists(request.templateId())) {
            throw unknown("Template %s does not exist".formatted(request.templateId()));
        }
        return transaction.execute(status -> {
            if (forThemselves) {
                participants.rememberFromToken(caller);
            }
            return facts.save(new ExecutionFact(request.executorId(), request.templateId(),
                    descriptionOf(request), now())).getId();
        });
    }

    /** The given description, or a snapshot of the template's description when none is given. */
    private String descriptionOf(RecordFactRequest request) {
        if (request.templateId() == null) {
            return request.description();
        }
        TemplateView template = templates.findAndLock(request.templateId())
                .filter(view -> !view.deleted())
                .orElseThrow(() -> unknown("Template %s does not exist".formatted(request.templateId())));
        if (request.hasOwnDescription()) {
            return request.description();
        }
        if (template.description() == null) {
            throw ApiException.invalid("description", "The template has no description, so give one");
        }
        return template.description();
    }

    /** Only the executor or an admin, and only once. */
    @Transactional
    public void finish(UUID factId, Caller caller) {
        ExecutionFact fact = find(factId);
        if (!fact.isExecutedBy(caller.id()) && !caller.isAdmin()) {
            throw ApiException.forbidden("You are not allowed to finish this execution fact");
        }
        if (fact.isFinished()) {
            throw ApiException.conflict("Execution fact %s is already finished".formatted(factId));
        }
        fact.finish(now());
    }

    /** Only the executor or an admin, and only while nobody has testified the fact. */
    @Transactional
    public void delete(UUID factId, Caller caller) {
        ExecutionFact fact = find(factId);
        if (!fact.isExecutedBy(caller.id()) && !caller.isAdmin()) {
            throw ApiException.forbidden("You are not allowed to delete this execution fact");
        }
        if (testimonies.existsByFactId(factId)) {
            throw ApiException.conflict("You can not delete this execution fact as it was testified");
        }
        facts.delete(fact);
    }

    /** The caller testifies someone else's fact, once. */
    @Transactional
    public UUID testify(UUID factId, Caller caller) {
        ExecutionFact fact = find(factId);
        if (fact.isExecutedBy(caller.id())) {
            throw ApiException.forbidden("You can not testify your own execution fact");
        }
        if (testimonies.existsByFactIdAndWitnessId(factId, caller.id())) {
            throw ApiException.conflict("You have already testified execution fact %s".formatted(factId));
        }
        participants.rememberFromToken(caller);
        return testimonies.saveAndFlush(new Testimony(factId, caller.id(), now())).getId();
    }

    private ExecutionFact find(UUID factId) {
        return facts.findById(factId)
                .orElseThrow(() -> ApiException.notFound("Execution fact %s not found".formatted(factId)));
    }

    private static ApiException unknown(String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, detail);
    }

    /** Postgres keeps microseconds, so the time is cut to microseconds before it is stored. */
    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
