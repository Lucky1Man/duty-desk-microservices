package com.dutydesk.execution.fact;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.UUID;

/** Body of POST /api/v1/execution-facts. Without a description the template's description is copied. */
@RecordFactRequest.DescriptionOrTemplate
public record RecordFactRequest(
        @NotNull(message = "Execution fact must have executor id")
        UUID executorId,

        UUID templateId,

        @Size(max = 500)
        String description) {

    boolean hasOwnDescription() {
        return description != null && !description.isBlank();
    }

    /** A rule on the whole body, so the validation error has no single field. */
    @Constraint(validatedBy = DescriptionOrTemplateValidator.class)
    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface DescriptionOrTemplate {

        String message() default "You must provide either description for execution fact or template id.";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    public static class DescriptionOrTemplateValidator
            implements ConstraintValidator<DescriptionOrTemplate, RecordFactRequest> {

        @Override
        public boolean isValid(RecordFactRequest request, ConstraintValidatorContext context) {
            return request.templateId() != null || request.hasOwnDescription();
        }
    }
}
