-- When a task last moved to DONE. Tasks that were already DONE keep NULL: their real completion date is unknown.
ALTER TABLE tasks ADD COLUMN completed_at TIMESTAMP;
