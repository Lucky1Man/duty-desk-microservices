package com.dutydesk.execution.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Maps every exception to an RFC 7807 problem with the matching HTTP status. Standard Spring MVC errors
 * (malformed JSON, wrong parameter types, missing parameters, unknown routes) come from the parent class.
 * Messages never contain SQL, stack traces or Java method names.
 */
@RestControllerAdvice
public class ProblemHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ProblemHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException e, HttpServletRequest request) {
        return problem(e.status(), e.getMessage(), e.errors(), request);
    }

    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<Object> handleConflict(RuntimeException e, HttpServletRequest request) {
        log.warn("Conflict on {} {}", request.getMethod(), request.getRequestURI(), e);
        return problem(HttpStatus.CONFLICT, "The request conflicts with the current state", List.of(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException e, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "You are not allowed to perform this action", List.of(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception e, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", List.of(), request);
    }

    /** Bean Validation errors of a request body. A rule on the whole body (no single field) gets field null. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<FieldError> errors = Stream.concat(
                        e.getBindingResult().getFieldErrors().stream()
                                .map(error -> new FieldError(error.getField(), error.getDefaultMessage())),
                        e.getBindingResult().getGlobalErrors().stream()
                                .map(error -> new FieldError(null, error.getDefaultMessage())))
                .sorted(Comparator.comparing((FieldError error) -> String.valueOf(error.field()))
                        .thenComparing(FieldError::message))
                .toList();
        return problem(HttpStatus.BAD_REQUEST, "Validation failed", errors,
                ((ServletWebRequest) request).getRequest());
    }

    /** Adds the request path to problems produced by the standard Spring MVC handlers. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem && problem.getInstance() == null
                && request instanceof ServletWebRequest servletRequest) {
            problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
        }
        return super.handleExceptionInternal(e, body, headers, statusCode, request);
    }

    private static ResponseEntity<Object> problem(HttpStatusCode status, String detail, List<FieldError> errors,
                                                  HttpServletRequest request) {
        ProblemDetail problem = Problems.of(status, detail, request.getRequestURI());
        if (!errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }
}
