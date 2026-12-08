-- Flyway creates the configured owned schema before applying this baseline migration.
COMMENT ON SCHEMA identity IS
    'Owned by identity-service; domain objects require approved Flyway migrations.';
