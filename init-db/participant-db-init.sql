-- participant-service schema
-- Admin participant is seeded programmatically by AdminParticipantSeeder on first startup.

CREATE TABLE IF NOT EXISTS participants (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(100) NOT NULL,
    email     VARCHAR(320) UNIQUE NOT NULL,
    role      VARCHAR(50)  NOT NULL,
    version   BIGINT       NOT NULL DEFAULT 0
);
