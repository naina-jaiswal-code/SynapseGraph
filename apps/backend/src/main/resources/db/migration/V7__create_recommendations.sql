CREATE TABLE recommendations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id UUID NOT NULL,
    developer_id UUID NOT NULL,
    rank INTEGER NOT NULL,
    composite_score NUMERIC(5,2) NOT NULL,
    confidence VARCHAR(10) NOT NULL,
    explanation TEXT NULL,
    potential_concerns TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    snapshot JSONB NULL,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT fk_recommendations_task_id FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_recommendations_developer_id FOREIGN KEY (developer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_recommendations_confidence CHECK (confidence IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT ck_recommendations_status CHECK (status IN ('GENERATED', 'SHORTLISTED', 'ACCEPTED', 'REJECTED', 'OVERRIDDEN', 'EXPIRED')),
    CONSTRAINT ck_recommendations_rank CHECK (rank >= 1),
    CONSTRAINT ck_recommendations_score_range CHECK (composite_score >= 0 AND composite_score <= 100)
);

CREATE INDEX idx_recommendations_task_id ON recommendations (task_id);
CREATE INDEX idx_recommendations_developer_id ON recommendations (developer_id);

CREATE TABLE recommendation_dimension_scores (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recommendation_id UUID NOT NULL,
    dimension VARCHAR(50) NOT NULL,
    score NUMERIC(5,2) NOT NULL,
    weight NUMERIC(3,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_rec_dim_rec_dimension UNIQUE (recommendation_id, dimension),
    CONSTRAINT fk_rec_dim_scores_rec_id FOREIGN KEY (recommendation_id) REFERENCES recommendations (id) ON DELETE CASCADE,
    CONSTRAINT ck_rec_dim_score_range CHECK (score >= 0 AND score <= 100),
    CONSTRAINT ck_rec_dim_weight_range CHECK (weight >= 0 AND weight <= 1)
);

CREATE INDEX idx_rec_dim_scores_rec_id ON recommendation_dimension_scores (recommendation_id);

CREATE TABLE recommendation_feedback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recommendation_id UUID NOT NULL,
    feedback_type VARCHAR(20) NOT NULL,
    reason TEXT NULL,
    override_developer_id UUID NULL,
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT fk_rec_feedback_rec_id FOREIGN KEY (recommendation_id) REFERENCES recommendations (id) ON DELETE CASCADE,
    CONSTRAINT fk_rec_feedback_override_dev_id FOREIGN KEY (override_developer_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_rec_feedback_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_rec_feedback_type CHECK (feedback_type IN ('ACCEPTED', 'REJECTED', 'OVERRIDDEN'))
);

CREATE INDEX idx_rec_feedback_rec_id ON recommendation_feedback (recommendation_id);
