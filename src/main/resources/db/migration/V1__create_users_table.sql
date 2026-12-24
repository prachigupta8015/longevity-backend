CREATE TABLE users (
    id            UUID PRIMARY KEY,
    phone_number  VARCHAR(20)  NOT NULL UNIQUE,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(255) UNIQUE,
    date_of_birth DATE,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('PATIENT', 'TECHNICIAN', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL
);