-- Seed initial skills taxonomy
INSERT INTO skills (name, category) VALUES
    ('Java', 'Backend'),
    ('Spring Boot', 'Backend'),
    ('Python', 'Backend'),
    ('TypeScript', 'Frontend'),
    ('React', 'Frontend'),
    ('Next.js', 'Frontend'),
    ('PostgreSQL', 'Database'),
    ('Redis', 'Database'),
    ('Docker', 'DevOps'),
    ('Kubernetes', 'DevOps'),
    ('AWS', 'Cloud'),
    ('Azure', 'Cloud'),
    ('Machine Learning', 'AI'),
    ('Distributed Systems', 'Architecture'),
    ('System Design', 'Architecture');

-- Seed initial interests
INSERT INTO interests (name, category) VALUES
    ('Distributed Systems', 'Architecture'),
    ('Machine Learning', 'AI'),
    ('Open Source', 'Community'),
    ('Developer Experience', 'Engineering'),
    ('Performance Optimization', 'Engineering'),
    ('Security', 'Engineering');

-- Seed default recommendation weights in org_settings
INSERT INTO org_settings (key, value, description) VALUES
    ('rec_weights',
     '{"skillMatch": 0.40, "experienceRelevance": 0.20, "interestAlignment": 0.15, "bandwidthAvailability": 0.10, "careerGoalAlignment": 0.10, "historicalPerformance": 0.05}'::jsonb,
     'Default recommendation scoring dimension weights');

-- Seed default notification preferences flag
INSERT INTO org_settings (key, value, description) VALUES
    ('notification_defaults',
     '{"inAppEnabled": true, "emailEnabled": true}'::jsonb,
     'Default notification channel preferences for new users');

-- Seed feature flags
INSERT INTO org_settings (key, value, description) VALUES
    ('feature_flags',
     '{"githubIntegration": false, "jiraIntegration": false, "slackIntegration": false, "aiExplanations": true}'::jsonb,
     'Feature flag toggles for platform capabilities');
