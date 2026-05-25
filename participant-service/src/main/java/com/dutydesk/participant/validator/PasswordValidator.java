package com.dutydesk.participant.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<PasswordFormat, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return false;
        return value.chars().allMatch(ch ->
                Character.isLetter(ch) && Character.UnicodeScript.of(ch) == Character.UnicodeScript.LATIN ||
                        Character.isDigit(ch) ||
                        ch == '_' || ch == '-' || ch == '&'
        );
    }
}
