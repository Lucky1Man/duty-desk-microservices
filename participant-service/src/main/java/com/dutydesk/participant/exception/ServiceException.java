package com.dutydesk.participant.exception;

import org.springframework.http.HttpStatus;

public class ServiceException extends RuntimeException {

    private final HttpStatus statusCode;

    public ServiceException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public ServiceException(String message, HttpStatus statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public HttpStatus getStatusCode() {
        return statusCode;
    }
}
