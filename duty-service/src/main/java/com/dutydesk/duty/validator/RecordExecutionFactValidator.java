package com.dutydesk.duty.validator;

import com.dutydesk.duty.dto.RecordExecutionFactDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RecordExecutionFactValidator implements ConstraintValidator<DescriptionOrTemplateIdMustBePresent,
        RecordExecutionFactDTO> {

    @Override
    public boolean isValid(RecordExecutionFactDTO dto, ConstraintValidatorContext ctx) {
        return dto.getTemplateId() != null || dto.getDescription() != null;
    }
}
