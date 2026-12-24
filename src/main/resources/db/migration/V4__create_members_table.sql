-- Everyone whose health we track. The account holder is a member too (SELF).
-- Every table with health data points at member_id, never at user_id.
CREATE TABLE members (
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL REFERENCES users (id), -- the account. No cascade: health data must not vanish by accident
    relationship  VARCHAR(20)  NOT NULL
        CHECK (relationship IN ('SELF', 'SPOUSE', 'PARENT', 'CHILD', 'SIBLING', 'GRANDPARENT', 'OTHER')),
    name          VARCHAR(100) NOT NULL,
    date_of_birth DATE,
    gender        VARCHAR(10) CHECK (gender IN ('MALE', 'FEMALE')),
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    removed_at    TIMESTAMPTZ,                                 -- removed members are hidden; their reports stay
    -- Only accounts from before sign-up existed can lack these
    CHECK (relationship = 'SELF' OR (date_of_birth IS NOT NULL AND gender IS NOT NULL)),
    CHECK (relationship <> 'SELF' OR removed_at IS NULL)
);
CREATE INDEX idx_members_user_id ON members (user_id, created_at);
CREATE UNIQUE INDEX uq_members_one_self_per_user ON members (user_id) WHERE relationship = 'SELF';

-- Existing patients become their own first member
INSERT INTO members (id, user_id, relationship, name, date_of_birth, gender, created_at, updated_at)
SELECT gen_random_uuid(), id, 'SELF', name, date_of_birth, gender, created_at, updated_at
FROM users
WHERE role = 'PATIENT';
