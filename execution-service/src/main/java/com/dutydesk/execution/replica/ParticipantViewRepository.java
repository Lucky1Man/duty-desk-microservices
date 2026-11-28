package com.dutydesk.execution.replica;

import com.dutydesk.execution.web.Caller;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** The local, read-only copy of participants owned by identity-service. */
@Repository
public class ParticipantViewRepository {

    /** Version of a row built from JWT claims: any real event (version >= 0) replaces it. */
    static final long FROM_TOKEN = -1;

    private final NamedParameterJdbcTemplate jdbc;

    public ParticipantViewRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Applies an event: inserts the participant, or updates it when the event is newer than the stored row. */
    public boolean apply(UUID id, String fullName, String email, long version) {
        return jdbc.update("""
                INSERT INTO participant_view (id, full_name, email, version)
                VALUES (:id, :fullName, :email, :version)
                ON CONFLICT (id) DO UPDATE
                    SET full_name = EXCLUDED.full_name, email = EXCLUDED.email, version = EXCLUDED.version
                    WHERE participant_view.version < EXCLUDED.version
                """, new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("fullName", fullName)
                .addValue("email", email)
                .addValue("version", version)) > 0;
    }

    /**
     * A caller acting for themselves is proven to exist by the signed token, so their row is created from the
     * claims if the registration event has not arrived yet. An existing row is never touched.
     */
    public void rememberFromToken(Caller caller) {
        jdbc.update("""
                INSERT INTO participant_view (id, full_name, email, version)
                VALUES (:id, :fullName, :email, :version)
                ON CONFLICT (id) DO NOTHING
                """, new MapSqlParameterSource()
                .addValue("id", caller.id())
                .addValue("fullName", caller.fullName())
                .addValue("email", caller.email())
                .addValue("version", FROM_TOKEN));
    }

    public boolean exists(UUID id) {
        Boolean exists = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM participant_view WHERE id = :id)",
                new MapSqlParameterSource("id", id), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }
}
