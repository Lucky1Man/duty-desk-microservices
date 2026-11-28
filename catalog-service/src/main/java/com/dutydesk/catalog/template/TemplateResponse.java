package com.dutydesk.catalog.template;

import java.util.UUID;

import static com.dutydesk.catalog.web.Masking.maskIf;

/** A template as the API shows it. Guests get the name and description masked. */
public record TemplateResponse(UUID id, String name, String description) {

    public static TemplateResponse of(Template template, boolean masked) {
        return new TemplateResponse(template.getId(), maskIf(masked, template.getName()),
                maskIf(masked, template.getDescription()));
    }
}
