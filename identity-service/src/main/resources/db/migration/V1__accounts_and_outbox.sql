-- Identity & Access owns one aggregate: the account (credentials and profile together).
CREATE TABLE accounts
(
    id            uuid PRIMARY KEY,
    email         varchar(320) NOT NULL,
    password_hash varchar(60)  NOT NULL,
    full_name     varchar(100) NOT NULL,
    role          varchar(20)  NOT NULL,
    version       bigint       NOT NULL,
    CONSTRAINT accounts_email_key UNIQUE (email),
    CONSTRAINT accounts_role_check CHECK (role IN ('ADMIN', 'PARTICIPANT', 'GUEST'))
);

CREATE INDEX accounts_full_name_index ON accounts (full_name, id);

-- Transactional outbox: events are written in the same transaction as the account and relayed to RabbitMQ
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
