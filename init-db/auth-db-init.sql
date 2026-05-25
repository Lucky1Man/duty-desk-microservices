-- auth-service schema
-- Credentials are seeded programmatically by AdminSeeder on first startup.

CREATE TABLE IF NOT EXISTS credentials (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(320) UNIQUE NOT NULL,
    password_hash VARCHAR(60)  NOT NULL,
    role          VARCHAR(50)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0
);
