-- Gym Membership System - PostgreSQL schema (Supabase)
-- The app runs this automatically on startup. Safe to run more than once.

CREATE TABLE IF NOT EXISTS admins (
    id       VARCHAR(10)  PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    email    VARCHAR(100),
    contact  VARCHAR(30)
);

CREATE TABLE IF NOT EXISTS trainers (
    id       VARCHAR(10)  PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    email    VARCHAR(100),
    contact  VARCHAR(30)
);

CREATE TABLE IF NOT EXISTS trainer_slots (
    trainer_id VARCHAR(10) NOT NULL REFERENCES trainers(id) ON DELETE CASCADE,
    slot       VARCHAR(30) NOT NULL,
    PRIMARY KEY (trainer_id, slot)
);

CREATE TABLE IF NOT EXISTS members (
    id          VARCHAR(10)  PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(100),
    contact     VARCHAR(30),
    plan_type   VARCHAR(20)  NOT NULL,
    start_date  DATE,
    end_date    DATE,
    status      VARCHAR(10)  NOT NULL
);

CREATE TABLE IF NOT EXISTS payments (
    id            VARCHAR(12)   PRIMARY KEY,
    member_id     VARCHAR(10)   NOT NULL REFERENCES members(id) ON DELETE CASCADE,
    amount        NUMERIC(10,2) NOT NULL,
    pricing_type  VARCHAR(40)   NOT NULL,
    paid_on       DATE          NOT NULL,
    status        VARCHAR(12)   NOT NULL
);

CREATE TABLE IF NOT EXISTS sessions (
    id          VARCHAR(10) PRIMARY KEY,
    member_id   VARCHAR(10) NOT NULL REFERENCES members(id) ON DELETE CASCADE,
    trainer_id  VARCHAR(10) NOT NULL REFERENCES trainers(id) ON DELETE CASCADE,
    slot        VARCHAR(30) NOT NULL,
    status      VARCHAR(12) NOT NULL
);

CREATE TABLE IF NOT EXISTS attendance (
    id             VARCHAR(12) PRIMARY KEY,
    member_id      VARCHAR(10) NOT NULL REFERENCES members(id) ON DELETE CASCADE,
    checked_in_at  TIMESTAMP   NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
    id          SERIAL       PRIMARY KEY,
    trainer_id  VARCHAR(10)  NOT NULL REFERENCES trainers(id) ON DELETE CASCADE,
    message     VARCHAR(200) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT now()
);

-- Supabase also exposes tables through its public REST API. Turning on row level
-- security with no policies blocks that API, while this app (connecting as the
-- database owner over JDBC) still has full access.
ALTER TABLE admins        ENABLE ROW LEVEL SECURITY;
ALTER TABLE trainers      ENABLE ROW LEVEL SECURITY;
ALTER TABLE trainer_slots ENABLE ROW LEVEL SECURITY;
ALTER TABLE members       ENABLE ROW LEVEL SECURITY;
ALTER TABLE payments      ENABLE ROW LEVEL SECURITY;
ALTER TABLE sessions      ENABLE ROW LEVEL SECURITY;
ALTER TABLE attendance    ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
