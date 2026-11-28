package com.dutydesk.execution.fact;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The read side. Facts are joined with the local replicas for executor, witness and template names: one
 * database, plain SQL joins, no call to another service.
 */
@Repository
public class FactQueries {

    /** A fact with the names from the replicas. templateName is null when the fact has no template. */
    public record FactRow(UUID id, UUID executorId, String executorFullName, UUID templateId, String templateName,
                          String description, Instant startTime, Instant finishTime) {
    }

    public record TestimonyRow(UUID id, UUID factId, UUID witnessId, String witnessFullName, Instant timestamp) {
    }

    /** Which facts a range query matches. */
    public enum Range {
        /** Started or finished in the range. */
        ALL("(f.start_time BETWEEN :from AND :to OR f.finish_time BETWEEN :from AND :to)"),
        /** Unfinished and started in the range. */
        ACTIVE("f.start_time BETWEEN :from AND :to AND f.finish_time IS NULL"),
        /** Finished in the range. */
        FINISHED("f.finish_time BETWEEN :from AND :to");

        private final String condition;

        Range(String condition) {
            this.condition = condition;
        }
    }

    private static final String SELECT_FACTS = """
            SELECT f.id, f.executor_id, p.full_name AS executor_full_name, f.template_id, t.name AS template_name,
                   f.description, f.start_time, f.finish_time
            FROM execution_facts f
                     LEFT JOIN participant_view p ON p.id = f.executor_id
                     LEFT JOIN template_view t ON t.id = f.template_id AND NOT t.deleted
            """;

    private static final String SELECT_TESTIMONIES = """
            SELECT s.id, s.execution_fact_id, s.witness_id, p.full_name AS witness_full_name, s.timestamp
            FROM testimonies s
                     LEFT JOIN participant_view p ON p.id = s.witness_id
            """;

    private static final RowMapper<FactRow> FACT = (rs, rowNum) -> new FactRow(
            rs.getObject("id", UUID.class), rs.getObject("executor_id", UUID.class),
            rs.getString("executor_full_name"), rs.getObject("template_id", UUID.class),
            rs.getString("template_name"), rs.getString("description"),
            instant(rs, "start_time"), instant(rs, "finish_time"));

    private static final RowMapper<TestimonyRow> TESTIMONY = (rs, rowNum) -> new TestimonyRow(
            rs.getObject("id", UUID.class), rs.getObject("execution_fact_id", UUID.class),
            rs.getObject("witness_id", UUID.class), rs.getString("witness_full_name"), instant(rs, "timestamp"));

    private final NamedParameterJdbcTemplate jdbc;

    public FactQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<FactRow> findFact(UUID id) {
        return jdbc.query(SELECT_FACTS + "WHERE f.id = :id", new MapSqlParameterSource("id", id), FACT)
                .stream().findFirst();
    }

    public boolean factExists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM execution_facts WHERE id = :id)",
                new MapSqlParameterSource("id", id), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    /** One page of facts in the range, newest start time first. executorId may be null for everyone. */
    public List<FactRow> findFacts(Range range, Instant from, Instant to, UUID executorId, int page, int pageSize) {
        MapSqlParameterSource parameters = rangeParameters(from, to, executorId)
                .addValue("limit", pageSize)
                .addValue("offset", (long) page * pageSize);
        return jdbc.query(SELECT_FACTS + where(range, executorId)
                + " ORDER BY f.start_time DESC, f.id DESC LIMIT :limit OFFSET :offset", parameters, FACT);
    }

    public long countFacts(Range range, Instant from, Instant to, UUID executorId) {
        Long count = jdbc.queryForObject("SELECT count(*) FROM execution_facts f " + where(range, executorId),
                rangeParameters(from, to, executorId), Long.class);
        return count == null ? 0 : count;
    }

    /** The testimonies of several facts at once (no N+1 queries), oldest first. */
    public List<TestimonyRow> findTestimonies(Collection<UUID> factIds) {
        if (factIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query(SELECT_TESTIMONIES + "WHERE s.execution_fact_id IN (:factIds) ORDER BY s.timestamp, s.id",
                new MapSqlParameterSource("factIds", factIds), TESTIMONY);
    }

    /** One page of a fact's testimonies, oldest first. */
    public List<TestimonyRow> findTestimonies(UUID factId, int page, int pageSize) {
        return jdbc.query(SELECT_TESTIMONIES
                        + "WHERE s.execution_fact_id = :factId ORDER BY s.timestamp, s.id LIMIT :limit OFFSET :offset",
                new MapSqlParameterSource("factId", factId)
                        .addValue("limit", pageSize)
                        .addValue("offset", (long) page * pageSize), TESTIMONY);
    }

    public long countTestimonies(UUID factId) {
        Long count = jdbc.queryForObject("SELECT count(*) FROM testimonies WHERE execution_fact_id = :factId",
                new MapSqlParameterSource("factId", factId), Long.class);
        return count == null ? 0 : count;
    }

    private static String where(Range range, UUID executorId) {
        return "WHERE " + range.condition + (executorId == null ? "" : " AND f.executor_id = :executorId");
    }

    private static MapSqlParameterSource rangeParameters(Instant from, Instant to, UUID executorId) {
        return new MapSqlParameterSource()
                .addValue("from", from.atOffset(ZoneOffset.UTC))
                .addValue("to", to.atOffset(ZoneOffset.UTC))
                .addValue("executorId", executorId);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}
