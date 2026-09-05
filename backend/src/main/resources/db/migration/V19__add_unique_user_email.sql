-- One account per email address. Prevents duplicate accounts when a registration and a first Google
-- sign-in (or two concurrent Google sign-ins) for the same email race each other.
CREATE UNIQUE INDEX ux_users_email ON users (email);
