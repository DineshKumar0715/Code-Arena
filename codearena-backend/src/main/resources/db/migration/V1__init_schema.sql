-- CodeArena Milestone 1: Initial normalized PostgreSQL schema

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL DEFAULT 'PARTICIPANT',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE contests (
    id              BIGSERIAL PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    start_time      TIMESTAMPTZ  NOT NULL,
    end_time        TIMESTAMPTZ  NOT NULL,
    penalty_minutes INTEGER      NOT NULL DEFAULT 20,
    created_by      BIGINT       NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_contests_end_after_start CHECK (end_time > start_time),
    CONSTRAINT chk_contests_penalty_non_negative CHECK (penalty_minutes >= 0)
);

CREATE TABLE problems (
    id         BIGSERIAL PRIMARY KEY,
    contest_id BIGINT       NOT NULL REFERENCES contests(id) ON DELETE CASCADE,
    code       VARCHAR(20)  NOT NULL,
    title      VARCHAR(200) NOT NULL,
    statement  TEXT         NOT NULL,
    difficulty VARCHAR(20)  NOT NULL,
    points     INTEGER      NOT NULL,
    CONSTRAINT uq_problems_contest_code UNIQUE (contest_id, code),
    CONSTRAINT chk_problems_points_positive CHECK (points > 0)
);

CREATE TABLE contest_registrations (
    id            BIGSERIAL PRIMARY KEY,
    contest_id    BIGINT      NOT NULL REFERENCES contests(id) ON DELETE CASCADE,
    user_id       BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_contest_registrations_contest_user UNIQUE (contest_id, user_id)
);

CREATE TABLE submissions (
    id                BIGSERIAL PRIMARY KEY,
    idempotency_key   VARCHAR(128) NOT NULL UNIQUE,
    contest_id        BIGINT       NOT NULL REFERENCES contests(id) ON DELETE CASCADE,
    problem_id        BIGINT       NOT NULL REFERENCES problems(id) ON DELETE CASCADE,
    user_id           BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    language          VARCHAR(30)  NOT NULL,
    source_code       TEXT         NOT NULL,
    verdict           VARCHAR(30)  NOT NULL,
    execution_time_ms INTEGER,
    submitted_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_submissions_execution_time_non_negative CHECK (execution_time_ms IS NULL OR execution_time_ms >= 0)
);

CREATE INDEX idx_submissions_contest_user_problem_submitted_at
    ON submissions (contest_id, user_id, problem_id, submitted_at);

CREATE INDEX idx_submissions_contest_verdict
    ON submissions (contest_id, verdict);

CREATE INDEX idx_contests_created_by
    ON contests (created_by);

CREATE INDEX idx_contest_registrations_user_id
    ON contest_registrations (user_id);

