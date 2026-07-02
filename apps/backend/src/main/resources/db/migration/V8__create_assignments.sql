CREATE TABLE assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id UUID NOT NULL,
    developer_id UUID NOT NULL,
    manager_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    allocation_pct NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    message TEXT NULL,
    decline_reason TEXT NULL,
    outcome_summary TEXT NULL,
    performance_rating INTEGER NULL,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    accepted_at TIMESTAMPTZ NULL,
    declined_at TIMESTAMPTZ NULL,
    completed_at TIMESTAMPTZ NULL,
    cancelled_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT fk_assignments_task_id FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_assignments_developer_id FOREIGN KEY (developer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_assignments_manager_id FOREIGN KEY (manager_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_assignments_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_allocation_range CHECK (allocation_pct > 0 AND allocation_pct <= 100),
    CONSTRAINT ck_rating_range CHECK (performance_rating IS NULL OR (performance_rating >= 1 AND performance_rating <= 5))
);

CREATE INDEX idx_assignments_task_id ON assignments (task_id);
CREATE INDEX idx_assignments_developer_id ON assignments (developer_id);
CREATE INDEX idx_assignments_status ON assignments (status);
