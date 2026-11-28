package com.dutydesk.catalog.template;

import com.dutydesk.catalog.web.Caller;
import com.dutydesk.catalog.web.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** Templates are readable by everyone logged in; only admins change them (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/templates")
public class TemplateController {

    /** Body of every 201 Created response. */
    public record Created(UUID id) {
    }

    private final TemplateService templates;

    public TemplateController(TemplateService templates) {
        this.templates = templates;
    }

    @GetMapping
    public PageResponse<TemplateResponse> list(
            @RequestParam(required = false) String fuzzyName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageResponse.DEFAULT_PAGE_SIZE) int pageSize,
            Caller caller) {
        return templates.list(fuzzyName, page, pageSize, caller);
    }

    @GetMapping("/{id}")
    public TemplateResponse get(@PathVariable UUID id, Caller caller) {
        return templates.get(id, caller);
    }

    @GetMapping("/by-name/{name}")
    public TemplateResponse getByName(@PathVariable String name, Caller caller) {
        return templates.getByName(name, caller);
    }

    @PostMapping
    public ResponseEntity<Created> create(@Valid @RequestBody TemplateRequests.Create request) {
        UUID id = templates.create(request);
        return ResponseEntity.created(URI.create("/api/v1/templates/" + id)).body(new Created(id));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable UUID id, @Valid @RequestBody TemplateRequests.Update request) {
        templates.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        templates.delete(id);
    }
}
