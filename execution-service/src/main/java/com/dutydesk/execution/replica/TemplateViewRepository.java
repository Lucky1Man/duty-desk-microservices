package com.dutydesk.execution.replica;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/** The local, read-only copy of templates owned by catalog-service. */
@Repository
public class TemplateViewRepository {

    /** A replicated template. A deleted one is a tombstone without name or description. */
    public record TemplateView(UUID id, String name, String description, boolean deleted) {
    }

    private static final RowMapper<TemplateView> ROW = (rs, rowNum) -> new TemplateView(
            rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("description"),
            rs.getBoolean("deleted"));

    private final NamedParameterJdbcTemplate jdbc;

    public TemplateViewRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Applies TemplateCreated or TemplateChanged when it is newer than the stored row. */
    public boolean apply(UUID id, String name, String description, long version) {
        return upsert(id, name, description, false, version);
    }

    /** Applies TemplateDeleted: keeps a tombstone so that older events can not bring the template back. */
    public boolean applyDeleted(UUID id, long version) {
        return upsert(id, null, null, true, version);
    }

    public Optional<TemplateView> find(UUID id) {
        return jdbc.query("SELECT * FROM template_view WHERE id = :id", new MapSqlParameterSource("id", id), ROW)
                .stream().findFirst();
    }

    /**
     * Reads the template and holds a share lock until the transaction ends. A TemplateDeleted event that arrives
     * meanwhile waits, and then also detaches the fact that is being recorded.
     */
    public Optional<TemplateView> findAndLock(UUID id) {
        return jdbc.query("SELECT * FROM template_view WHERE id = :id FOR SHARE",
                new MapSqlParameterSource("id", id), ROW).stream().findFirst();
    }

    private boolean upsert(UUID id, String name, String description, boolean deleted, long version) {
        return jdbc.update("""
                INSERT INTO template_view (id, name, description, deleted, version)
                VALUES (:id, :name, :description, :deleted, :version)
                ON CONFLICT (id) DO UPDATE
                    SET name = EXCLUDED.name, description = EXCLUDED.description,
                        deleted = EXCLUDED.deleted, version = EXCLUDED.version
                    WHERE template_view.version < EXCLUDED.version
                """, new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("name", name)
                .addValue("description", description)
                .addValue("deleted", deleted)
                .addValue("version", version)) > 0;
    }
}
