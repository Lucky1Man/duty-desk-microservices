-- Duty Catalog owns the templates. Fuzzy search by name uses trigram similarity (pg_trgm).
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE templates
(
    id          uuid PRIMARY KEY,
    name        varchar(100) NOT NULL,
    description varchar(500),
    version     bigint       NOT NULL,
    CONSTRAINT templates_name_key UNIQUE (name)
);

CREATE INDEX templates_name_fuzzy_search_index ON templates USING GIN (name gin_trgm_ops);

-- Transactional outbox: events are written in the same transaction as the template and relayed to RabbitMQ
-- after commit. A relayed event is deleted.
CREATE TABLE outbox_events
(
    id          bigserial PRIMARY KEY,
    event_id    uuid         NOT NULL,
    event_type  varchar(100) NOT NULL,
    routing_key varchar(100) NOT NULL,
    payload     text         NOT NULL,
    occurred_at timestamptz  NOT NULL
);
