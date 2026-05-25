package com.dutydesk.duty.exception;

import org.springframework.http.HttpStatus;

import java.util.UUID;

public class ParticipantNotFoundException extends ServiceException {

    public ParticipantNotFoundException(UUID id) {
        super("Participant with id %s not found".formatted(id), HttpStatus.UNPROCESSABLE_ENTITY);
    }

    public ParticipantNotFoundException(String identifier) {
        super("Participant with identifier %s not found".formatted(identifier), HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
