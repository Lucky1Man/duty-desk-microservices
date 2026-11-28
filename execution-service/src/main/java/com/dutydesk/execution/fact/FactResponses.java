package com.dutydesk.execution.fact;

import com.dutydesk.execution.fact.FactQueries.FactRow;
import com.dutydesk.execution.fact.FactQueries.TestimonyRow;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static com.dutydesk.execution.web.Masking.maskIf;

/** Response bodies. Times are shown in the request time zone; guests get names and descriptions masked. */
public final class FactResponses {

    private FactResponses() {
    }

    public record Fact(UUID id, UUID executorId, String executorFullName, UUID templateId, String templateName,
                       String description, OffsetDateTime startTime, OffsetDateTime finishTime,
                       List<Testimony> testimonies) {
    }

    public record Testimony(UUID id, UUID witnessId, String witnessFullName, OffsetDateTime timestamp) {
    }

    /** How a response is rendered for the current request. */
    public record View(ZoneId zone, boolean masked) {

        public Fact fact(FactRow row, List<TestimonyRow> testimonies) {
            return new Fact(row.id(), row.executorId(), maskIf(masked, row.executorFullName()), row.templateId(),
                    maskIf(masked, row.templateName()), maskIf(masked, row.description()), time(row.startTime()),
                    time(row.finishTime()), testimonies.stream().map(this::testimony).toList());
        }

        public Testimony testimony(TestimonyRow row) {
            return new Testimony(row.id(), row.witnessId(), maskIf(masked, row.witnessFullName()),
                    time(row.timestamp()));
        }

        private OffsetDateTime time(Instant instant) {
            return instant == null ? null : instant.atZone(zone).toOffsetDateTime();
        }
    }
}
