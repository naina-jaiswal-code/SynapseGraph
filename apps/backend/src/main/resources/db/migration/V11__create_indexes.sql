-- Composite indexes per indexing strategy

CREATE INDEX idx_assignments_dev_status ON assignments (developer_id, status);

CREATE INDEX idx_tasks_status_created_by ON tasks (status, created_by);

CREATE INDEX idx_audit_logs_entity_date ON audit_logs (entity_type, entity_id, created_at);

-- Partial indexes per indexing strategy

CREATE INDEX idx_notifications_unread ON notifications (user_id, created_at) WHERE read = false;

CREATE INDEX idx_tasks_open ON tasks (created_at) WHERE status = 'OPEN';

CREATE INDEX idx_assignments_active ON assignments (developer_id, assigned_at)
    WHERE status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS');

-- Additional foreign key indexes not yet created in prior migrations

CREATE INDEX idx_recommendations_task_rank ON recommendations (task_id, rank);

CREATE INDEX idx_assignments_manager_id ON assignments (manager_id);

CREATE INDEX idx_tasks_domain ON tasks (domain) WHERE domain IS NOT NULL;
