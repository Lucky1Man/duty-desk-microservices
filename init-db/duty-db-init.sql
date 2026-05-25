-- duty-service schema — populated in Session 2

CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE IF NOT EXISTS templates (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) UNIQUE NOT NULL,
    description VARCHAR(500),
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_templates_name_trgm ON templates USING GIN (name gin_trgm_ops);

CREATE TABLE IF NOT EXISTS execution_facts (
    id          UUID      PRIMARY KEY DEFAULT gen_random_uuid(),
    start_time  TIMESTAMP NOT NULL,
    finish_time TIMESTAMP,
    executor_id UUID      NOT NULL,
    template_id UUID      REFERENCES templates (id),
    description VARCHAR(500) NOT NULL,
    version     BIGINT    NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ef_start_time  ON execution_facts (start_time);
CREATE INDEX IF NOT EXISTS idx_ef_finish_time ON execution_facts (finish_time);

CREATE TABLE IF NOT EXISTS testimonies (
    id                UUID      PRIMARY KEY DEFAULT gen_random_uuid(),
    execution_fact_id UUID      NOT NULL REFERENCES execution_facts (id),
    witness_id        UUID      NOT NULL,
    testified_at      TIMESTAMP NOT NULL
);
