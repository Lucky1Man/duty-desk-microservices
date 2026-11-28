package com.dutydesk.catalog.template;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies of the catalog API. */
public final class TemplateRequests {

    private TemplateRequests() {
    }

    public record Create(
            @NotNull(message = "Template must have name")
            @Size(min = 1, max = 100)
            String name,

            @Size(min = 1, max = 500)
            String description) {
    }

    /** Only the given (non-null) fields change. */
    public record Update(
            @Size(min = 1, max = 100)
            String name,

            @Size(min = 1, max = 500)
            String description) {
    }
}
