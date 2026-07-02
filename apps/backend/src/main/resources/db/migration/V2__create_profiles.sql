CREATE TABLE profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    title VARCHAR(200) NULL,
    bio TEXT NULL,
    location VARCHAR(100) NULL,
    timezone VARCHAR(50) NULL DEFAULT 'UTC',
    avatar_url VARCHAR(500) NULL,
    linkedin_url VARCHAR(500) NULL,
    github_username VARCHAR(100) NULL,
    completeness_pct NUMERIC(5,2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_profiles_user_id UNIQUE (user_id),
    CONSTRAINT fk_profiles_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_profiles_completeness_range CHECK (completeness_pct >= 0 AND completeness_pct <= 100)
);

CREATE INDEX idx_profiles_user_id ON profiles (user_id);
