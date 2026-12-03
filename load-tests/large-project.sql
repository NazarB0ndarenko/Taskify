-- Creates "Load test project (JMeter)": emma.brown@example.com owns it, every other USER account is a
-- member, and it has :tasks tasks (default 2000) with assignees, labels, deadlines and completion dates.
-- Run: docker compose exec -T postgres_db psql -U Admin -d task-manager -v tasks=2000 < load-tests/large-project.sql
-- Remove with cleanup-large-project.sql (deleting the project cascades to everything below).
\set ON_ERROR_STOP on
\if :{?tasks}
\else
  \set tasks 2000
\endif

BEGIN;

INSERT INTO projects (title, description, created_at)
VALUES ('Load test project (JMeter)', 'Synthetic data for load-tests/, safe to delete', NOW() - INTERVAL '90 days');

INSERT INTO project_configurations (project_id, is_public, max_participants)
SELECT id, FALSE, 100 FROM projects WHERE title = 'Load test project (JMeter)';

INSERT INTO project_members (user_id, project_id, project_role, join_date)
SELECT u.user_id, p.id,
       CASE WHEN u.email = 'emma.brown@example.com' THEN 'OWNER' ELSE 'USER' END,
       NOW() - INTERVAL '60 days'
FROM users u
CROSS JOIN projects p
WHERE p.title = 'Load test project (JMeter)' AND u.role = 'USER' AND u.email_verified;

INSERT INTO tasks (title, description, priority, status, deadline, created_at, completed_at, project_id)
SELECT 'Load test task ' || g,
       CASE WHEN g % 3 = 0 THEN NULL ELSE 'Generated for the statistics load test' END,
       (ARRAY['LOW', 'MEDIUM', 'HIGH', 'CRITICAL', NULL])[1 + g % 5],
       (ARRAY['TODO', 'IN_PROGRESS', 'FOR_REVIEW', 'DONE'])[1 + g % 4],
       CASE WHEN g % 7 = 0 THEN NULL ELSE NOW() + ((g % 60) - 20) * INTERVAL '1 day' END,
       NOW() - (60 + g % 30) * INTERVAL '1 day',
       CASE WHEN g % 4 = 3 THEN NOW() - (g % 56) * INTERVAL '1 day' - (g % 24) * INTERVAL '1 hour' END,
       p.id
FROM generate_series(1, :tasks) AS g
CROSS JOIN projects p
WHERE p.title = 'Load test project (JMeter)';

-- one assignee per task, a second one on every third task
WITH p AS (SELECT id FROM projects WHERE title = 'Load test project (JMeter)'),
     m AS (SELECT pm.id, row_number() OVER (ORDER BY pm.id) - 1 AS rn, count(*) OVER () AS n
           FROM project_members pm JOIN p ON pm.project_id = p.id),
     t AS (SELECT tk.id, row_number() OVER (ORDER BY tk.id) AS rn
           FROM tasks tk JOIN p ON tk.project_id = p.id)
INSERT INTO member_task_assignment (member_id, task_id, assigned_on)
SELECT m.id, t.id, NOW() - INTERVAL '30 days' FROM t JOIN m ON m.rn = t.rn % m.n
UNION ALL
SELECT m.id, t.id, NOW() - INTERVAL '30 days' FROM t JOIN m ON m.rn = (t.rn + 1) % m.n WHERE t.rn % 3 = 0;

-- one of the first ten labels per task
WITH p AS (SELECT id FROM projects WHERE title = 'Load test project (JMeter)'),
     l AS (SELECT id, row_number() OVER (ORDER BY id) - 1 AS rn FROM task_labels ORDER BY id LIMIT 10),
     t AS (SELECT tk.id, row_number() OVER (ORDER BY tk.id) AS rn
           FROM tasks tk JOIN p ON tk.project_id = p.id)
INSERT INTO task_label_mapping (task_id, label_id)
SELECT t.id, l.id FROM t JOIN l ON l.rn = t.rn % 10;

COMMIT;

SELECT p.id AS project_id,
       (SELECT count(*) FROM tasks WHERE project_id = p.id) AS tasks,
       (SELECT count(*) FROM project_members WHERE project_id = p.id) AS members,
       (SELECT min(id) FROM tasks WHERE project_id = p.id) AS first_task_id
FROM projects p WHERE p.title = 'Load test project (JMeter)';
