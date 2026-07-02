CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    read BOOLEAN NOT NULL DEFAULT false,
    read_at TIMESTAMPTZ NULL,
    metadata JSONB NULL,
    archived BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT fk_notifications_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_notifications_type CHECK (type IN (
        'ASSIGNMENT_REQUEST', 'ASSIGNMENT_ACCEPTED', 'ASSIGNMENT_DECLINED',
        'ASSIGNMENT_COMPLETED', 'ASSIGNMENT_CANCELLED', 'RECOMMENDATION_READY',
        'TASK_STATUS_CHANGED', 'PROFILE_UPDATE_SUGGESTION', 'ROLE_CHANGED'
    ))
);

CREATE INDEX idx_notifications_user_id ON notifications (user_id);
CREATE INDEX idx_notifications_user_read ON notifications (user_id, read);

CREATE TABLE notification_preferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    type VARCHAR(50) NOT NULL,
    in_app_enabled BOOLEAN NOT NULL DEFAULT true,
    email_enabled BOOLEAN NOT NULL DEFAULT true,
    dnd_start TIME NULL,
    dnd_end TIME NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_notif_pref_user_type UNIQUE (user_id, type),
    CONSTRAINT fk_notif_pref_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_notif_pref_type CHECK (type IN (
        'ASSIGNMENT_REQUEST', 'ASSIGNMENT_ACCEPTED', 'ASSIGNMENT_DECLINED',
        'ASSIGNMENT_COMPLETED', 'ASSIGNMENT_CANCELLED', 'RECOMMENDATION_READY',
        'TASK_STATUS_CHANGED', 'PROFILE_UPDATE_SUGGESTION', 'ROLE_CHANGED'
    ))
);

CREATE INDEX idx_notif_pref_user_id ON notification_preferences (user_id);
