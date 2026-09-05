-- Email verification becomes an account property instead of the NOT_CONFIRMED role.

ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Until now an account left NOT_CONFIRMED only through email verification, a verified Google sign-in,
-- or by being created with another role (seeded/promoted staff, disabled accounts), so every other
-- account counts as verified.
UPDATE users SET email_verified = TRUE WHERE role <> 'NOT_CONFIRMED';

-- Unverified accounts become regular users; the missing verification now blocks them instead.
UPDATE users SET role = 'USER' WHERE role = 'NOT_CONFIRMED';

ALTER TABLE users ALTER COLUMN role SET DEFAULT 'USER';
