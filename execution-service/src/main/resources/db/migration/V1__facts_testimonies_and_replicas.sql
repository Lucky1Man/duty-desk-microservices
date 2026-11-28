-- Duty Execution owns execution facts and testimonies.
CREATE TABLE execution_facts
(
    id          uuid PRIMARY KEY,
    executor_id uuid         NOT NULL,
    -- Set to null when the template is deleted in the catalog (TemplateDeleted event).
    template_id uuid,
    -- Snapshot of what was done, copied from the template at record time and never refreshed.
    description varchar(500) NOT NULL,
    start_time  timestamptz  NOT NULL,
    finish_time timestamptz,
    version     bigint       NOT NULL
);

CREATE INDEX execution_facts_start_time_index ON execution_facts (start_time DESC, id DESC);
CREATE INDEX execution_facts_finish_time_index ON execution_facts (finish_time);
CREATE INDEX execution_facts_executor_index ON execution_facts (executor_id, start_time DESC);
CREATE INDEX execution_facts_template_index ON execution_facts (template_id);

CREATE TABLE testimonies
(
    id                uuid PRIMARY KEY,
    execution_fact_id uuid        NOT NULL REFERENCES execution_facts (id),
    witness_id        uuid        NOT NULL,
    timestamp         timestamptz NOT NULL,
    CONSTRAINT testimonies_witness_fact_key UNIQUE (execution_fact_id, witness_id)
);

-- Read-only replicas of data owned by other contexts, filled only from their events.
-- version is the source aggregate version; -1 marks a row created from JWT claims before the event arrived.
CREATE TABLE participant_view
(
    id        uuid PRIMARY KEY,
    full_name varchar(100) NOT NULL,
    email     varchar(320) NOT NULL,
    version   bigint       NOT NULL
);

-- A deleted template stays as a tombstone (deleted = true) so that late, older events can not revive it.
CREATE TABLE template_view
(
    id          uuid PRIMARY KEY,
    name        varchar(100),
    description varchar(500),
    deleted     boolean NOT NULL,
    version     bigint  NOT NULL
);
