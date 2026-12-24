-- Same names as the app uses
ALTER TABLE users RENAME COLUMN phone_number TO mobile_number;
ALTER TABLE users RENAME COLUMN full_name TO name;
ALTER TABLE users
    ADD COLUMN gender   VARCHAR(10) CHECK (gender IN ('MALE', 'FEMALE')),
    ADD COLUMN city     VARCHAR(100),
    ADD COLUMN language VARCHAR(2) NOT NULL DEFAULT 'EN' CHECK (language IN ('EN', 'AR'));

-- One row per SMS sent. Kept for a day, because the sending limits count these rows.
CREATE TABLE otp_codes (
    id            UUID PRIMARY KEY,
    mobile_number VARCHAR(20) NOT NULL,
    code_hash     VARCHAR(64) NOT NULL,
    ip_address    VARCHAR(45) NOT NULL,
    attempts      INT         NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    expires_at    TIMESTAMPTZ NOT NULL,
    consumed_at   TIMESTAMPTZ
);
CREATE INDEX idx_otp_codes_mobile_number ON otp_codes (mobile_number, created_at);
CREATE INDEX idx_otp_codes_ip_address ON otp_codes (ip_address, created_at);

-- Proof that a new number was verified, until its owner finishes signing up
CREATE TABLE registration_tokens (
    id            UUID PRIMARY KEY,
    mobile_number VARCHAR(20) NOT NULL,
    token_hash    VARCHAR(64) NOT NULL UNIQUE,
    expires_at    TIMESTAMPTZ NOT NULL
);

-- One row per signed-in device
CREATE TABLE user_sessions (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    platform   VARCHAR(10),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);
CREATE INDEX idx_user_sessions_user_id ON user_sessions (user_id);

-- Used tokens stay until the session ends, so we can tell when one is used twice
CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    session_id UUID        NOT NULL REFERENCES user_sessions (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    used_at    TIMESTAMPTZ
);
CREATE INDEX idx_refresh_tokens_session_id ON refresh_tokens (session_id);
