package com.dutydesk.catalog.template;

import com.dutydesk.catalog.outbox.Outbox;
import com.dutydesk.catalog.web.ApiException;
import com.dutydesk.catalog.web.Caller;
import com.dutydesk.catalog.web.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Template commands and queries. Every change stores its event in the outbox within the same transaction, so
 * execution-service learns about it without anyone calling it.
 */
@Service
@Transactional
public class TemplateService {

    private static final Sort ORDER = Sort.by("name", "id");

    private final TemplateRepository templates;
    private final Outbox outbox;

    public TemplateService(TemplateRepository templates, Outbox outbox) {
        this.templates = templates;
        this.outbox = outbox;
    }

    public UUID create(TemplateRequests.Create request) {
        if (templates.findByName(request.name()).isPresent()) {
            throw ApiException.conflict("Template with name %s already exists".formatted(request.name()));
        }
        Template template = templates.saveAndFlush(new Template(request.name(), request.description()));
        publish(TemplateEvent.created(template));
        return template.getId();
    }

    /** Changes the given fields. A rename to a name another template has is a conflict. */
    public void update(UUID id, TemplateRequests.Update request) {
        Template template = find(id);
        boolean changed = false;
        if (request.name() != null && !request.name().equals(template.getName())) {
            templates.findByName(request.name()).ifPresent(other -> {
                throw ApiException.conflict("Template with name %s already exists".formatted(request.name()));
            });
            template.rename(request.name());
            changed = true;
        }
        if (request.description() != null && !request.description().equals(template.getDescription())) {
            template.describe(request.description());
            changed = true;
        }
        if (changed) {
            templates.saveAndFlush(template);
            publish(TemplateEvent.changed(template));
        }
    }

    /** Facts recorded from the template stay; execution-service detaches them when it gets TemplateDeleted. */
    public void delete(UUID id) {
        Template template = find(id);
        templates.delete(template);
        templates.flush();
        publish(TemplateEvent.deleted(template));
    }

    @Transactional(readOnly = true)
    public TemplateResponse get(UUID id, Caller caller) {
        return TemplateResponse.of(find(id), caller.isGuest());
    }

    @Transactional(readOnly = true)
    public TemplateResponse getByName(String name, Caller caller) {
        Template template = templates.findByName(name)
                .orElseThrow(() -> ApiException.notFound("Template %s not found".formatted(name)));
        return TemplateResponse.of(template, caller.isGuest());
    }

    /** Sorted by name, or with a fuzzy name the most similar names first. */
    @Transactional(readOnly = true)
    public PageResponse<TemplateResponse> list(String fuzzyName, int page, int pageSize, Caller caller) {
        PageResponse.validate(page, pageSize);
        if (fuzzyName == null) {
            return PageResponse.of(templates.findAll(PageRequest.of(page, pageSize, ORDER)),
                    template -> TemplateResponse.of(template, caller.isGuest()));
        }
        if (fuzzyName.isEmpty() || fuzzyName.length() > 100) {
            throw ApiException.invalid("fuzzyName", "length must be between 1 and 100");
        }
        return PageResponse.of(templates.fuzzySearchByName(fuzzyName, PageRequest.of(page, pageSize)),
                template -> TemplateResponse.of(template, caller.isGuest()));
    }

    private Template find(UUID id) {
        return templates.findById(id)
                .orElseThrow(() -> ApiException.notFound("Template %s not found".formatted(id)));
    }

    private void publish(TemplateEvent event) {
        outbox.store(event.eventId(), event.type(), event.routingKey(), event.occurredAt(), event);
    }
}
