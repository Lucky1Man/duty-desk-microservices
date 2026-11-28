package com.dutydesk.catalog.template;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration events of the catalog: TemplateCreated, TemplateChanged and TemplateDeleted. Each carries the full
 * current state and the aggregate version (event-carried state transfer), so consumers never call back and can
 * drop events that are not newer than what they have. A deleted template has no name or description.
 */
public record TemplateEvent(UUID eventId, String type, Instant occurredAt, UUID templateId, long version,
                            String name, String description) {

    public static final String CREATED = "TemplateCreated";
    public static final String CHANGED = "TemplateChanged";
    public static final String DELETED = "TemplateDeleted";

    public static TemplateEvent created(Template template) {
        return of(CREATED, template, template.getVersion());
    }

    public static TemplateEvent changed(Template template) {
        return of(CHANGED, template, template.getVersion());
    }

    /** The version after the delete is one more than the last stored version. */
    public static TemplateEvent deleted(Template template) {
        return new TemplateEvent(UUID.randomUUID(), DELETED, Instant.now(), template.getId(),
                template.getVersion() + 1, null, null);
    }

    private static TemplateEvent of(String type, Template template, long version) {
        return new TemplateEvent(UUID.randomUUID(), type, Instant.now(), template.getId(), version,
                template.getName(), template.getDescription());
    }

    /** template.created, template.changed, template.deleted */
    public String routingKey() {
        return "template." + type.substring("Template".length()).toLowerCase();
    }
}
