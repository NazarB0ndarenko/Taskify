-- When a task last moved to DONE. Tasks that were already DONE keep NULL: their real completion date is unknown.
ALTER TABLE tasks ADD COLUMN completed_at TIMESTAMP;

-- The development test data (V18) is the exception: its DONE tasks get completion dates that fit their
-- creation dates and deadlines (some early, some a day late), so the project statistics have history to show.
-- 'Setup React Project Structure' matches the "John completed task" notification from 20 days ago.
-- Rows are matched by project and title, so a database without the test data is left untouched.
UPDATE tasks t
SET completed_at = NOW() - s.days_ago * INTERVAL '1 day'
FROM (VALUES
        (1, 'Setup React Project Structure', 20),
        (1, 'Design Database Schema', 19),
        (2, 'Setup React Native Project', 16),
        (2, 'Design UI Mockups', 11),
        (3, 'Export reports to CSV', 2),
        (4, 'Argument parser', 31),
        (4, 'Template engine', 22),
        (5, 'Brand colour palette', 33),
        (5, 'Landing page hero section', 14),
        (6, 'Literature review', 12),
        (7, 'Core movement', 18),
        (7, 'Level 1 layout', 15),
        (8, 'Get three contractor quotes', 6),
        (9, 'Inventory existing cron jobs', 9),
        (9, 'Set up Airflow on staging', 3),
        (12, 'Book the park', 1)
     ) AS s (project_id, title, days_ago)
WHERE t.project_id = s.project_id
  AND t.title = s.title
  AND t.status = 'DONE'
  AND t.completed_at IS NULL;
