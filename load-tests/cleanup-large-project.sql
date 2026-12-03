-- Removes the project created by large-project.sql. Its configuration, members, tasks, assignments and
-- label mappings are deleted by ON DELETE CASCADE.
DELETE FROM projects WHERE title = 'Load test project (JMeter)';
