package com.dutydesk.execution.fact;

import com.dutydesk.execution.fact.FactQueries.FactRow;
import com.dutydesk.execution.fact.FactQueries.Range;
import com.dutydesk.execution.fact.FactQueries.TestimonyRow;
import com.dutydesk.execution.fact.FactResponses.Fact;
import com.dutydesk.execution.fact.FactResponses.Testimony;
import com.dutydesk.execution.fact.FactResponses.View;
import com.dutydesk.execution.web.ApiException;
import com.dutydesk.execution.web.Caller;
import com.dutydesk.execution.web.PageResponse;
import com.dutydesk.execution.web.TimeZoneFilter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Range queries take "from" (required) and "to" (default: now) as local date-times like 2026-11-28T09:00:00,
 * read in the zone of the Time-Zone header (UTC when absent), and an optional executorId. Results are sorted
 * newest start time first. page >= 0, 1 <= pageSize <= 200.
 */
@RestController
@RequestMapping("/api/v1/execution-facts")
public class ExecutionFactController {

    private static final String DEFAULT_PAGE_SIZE = "" + PageResponse.DEFAULT_PAGE_SIZE;

    /** Body of every 201 Created response. */
    public record Created(UUID id) {
    }

    private final ExecutionFactService commands;
    private final FactQueries queries;

    public ExecutionFactController(ExecutionFactService commands, FactQueries queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @PostMapping
    public ResponseEntity<Created> record(@Valid @RequestBody RecordFactRequest request, Caller caller) {
        UUID id = commands.record(request, caller);
        return ResponseEntity.created(URI.create("/api/v1/execution-facts/" + id)).body(new Created(id));
    }

    @GetMapping("/{id}")
    public Fact get(@PathVariable UUID id, Caller caller,
                    @RequestAttribute(TimeZoneFilter.ATTRIBUTE) ZoneId zone) {
        FactRow fact = queries.findFact(id)
                .orElseThrow(() -> ApiException.notFound("Execution fact %s not found".formatted(id)));
        return new View(zone, caller.isGuest()).fact(fact, queries.findTestimonies(List.of(id)));
    }

    /** Facts that started or finished in the range. */
    @GetMapping
    public PageResponse<Fact> all(@RequestParam String from, @RequestParam(required = false) String to,
                                  @RequestParam(required = false) UUID executorId,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) int pageSize,
                                  Caller caller, @RequestAttribute(TimeZoneFilter.ATTRIBUTE) ZoneId zone) {
        return inRange(Range.ALL, from, to, executorId, page, pageSize, caller, zone);
    }

    /** Unfinished facts that started in the range. */
    @GetMapping("/active")
    public PageResponse<Fact> active(@RequestParam String from, @RequestParam(required = false) String to,
                                     @RequestParam(required = false) UUID executorId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) int pageSize,
                                     Caller caller, @RequestAttribute(TimeZoneFilter.ATTRIBUTE) ZoneId zone) {
        return inRange(Range.ACTIVE, from, to, executorId, page, pageSize, caller, zone);
    }

    /** Facts that finished in the range. */
    @GetMapping("/finished")
    public PageResponse<Fact> finished(@RequestParam String from, @RequestParam(required = false) String to,
                                       @RequestParam(required = false) UUID executorId,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) int pageSize,
                                       Caller caller, @RequestAttribute(TimeZoneFilter.ATTRIBUTE) ZoneId zone) {
        return inRange(Range.FINISHED, from, to, executorId, page, pageSize, caller, zone);
    }

    @PostMapping("/{id}/finish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finish(@PathVariable UUID id, Caller caller) {
        commands.finish(id, caller);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, Caller caller) {
        commands.delete(id, caller);
    }

    /** The caller testifies the fact. Testimonies are read through their fact, so there is no Location. */
    @PostMapping("/{id}/testimonies")
    @ResponseStatus(HttpStatus.CREATED)
    public Created testify(@PathVariable UUID id, Caller caller) {
        return new Created(commands.testify(id, caller));
    }

    /** Oldest first. */
    @GetMapping("/{id}/testimonies")
    public PageResponse<Testimony> testimonies(@PathVariable UUID id,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) int pageSize,
                                               Caller caller, @RequestAttribute(TimeZoneFilter.ATTRIBUTE) ZoneId zone) {
        PageResponse.validate(page, pageSize);
        if (!queries.factExists(id)) {
            throw ApiException.notFound("Execution fact %s not found".formatted(id));
        }
        View view = new View(zone, caller.isGuest());
        List<Testimony> items = queries.findTestimonies(id, page, pageSize).stream().map(view::testimony).toList();
        return PageResponse.of(items, page, pageSize, queries.countTestimonies(id));
    }

    private PageResponse<Fact> inRange(Range range, String from, String to, UUID executorId, int page,
                                       int pageSize, Caller caller, ZoneId zone) {
        PageResponse.validate(page, pageSize);
        Instant utcFrom = parseLocal("from", from, zone);
        Instant utcTo = to == null ? Instant.now() : parseLocal("to", to, zone);
        if (utcFrom.isAfter(utcTo)) {
            throw ApiException.invalid(null, "From date can not be after to date");
        }
        List<FactRow> rows = queries.findFacts(range, utcFrom, utcTo, executorId, page, pageSize);
        Map<UUID, List<TestimonyRow>> testimonies = queries.findTestimonies(rows.stream().map(FactRow::id).toList())
                .stream().collect(Collectors.groupingBy(TestimonyRow::factId));
        View view = new View(zone, caller.isGuest());
        List<Fact> items = rows.stream()
                .map(row -> view.fact(row, testimonies.getOrDefault(row.id(), List.of())))
                .toList();
        return PageResponse.of(items, page, pageSize, queries.countFacts(range, utcFrom, utcTo, executorId));
    }

    /** A local date-time without offset, read in the request time zone. */
    private static Instant parseLocal(String parameter, String value, ZoneId zone) {
        try {
            return LocalDateTime.parse(value).atZone(zone).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.invalid(parameter, "must be a local date-time like 2026-11-28T09:00:00");
        }
    }
}
