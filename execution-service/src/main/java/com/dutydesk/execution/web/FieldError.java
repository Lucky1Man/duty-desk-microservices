package com.dutydesk.execution.web;

/** One invalid input in a validation problem. {@code field} is null when the rule spans several fields. */
public record FieldError(String field, String message) {
}
